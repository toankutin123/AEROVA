package com.airline.service.transfer;

import com.airline.dto.transfer.TransferDtos.CancelRequest;
import com.airline.dto.transfer.TransferDtos.DriverApplication;
import com.airline.dto.transfer.TransferDtos.RatesRequest;
import com.airline.dto.transfer.TransferDtos.ReadyRequest;
import com.airline.dto.transfer.TransferDtos.ResolveRequest;
import com.airline.dto.transfer.TransferDtos.ReviewRequest;
import com.airline.dto.transfer.TransferDtos.StatusRequest;
import com.airline.dto.transfer.TransferDtos.TransferCreate;
import com.airline.repository.account.AccountRepository;
import com.airline.service.account.AccountService;
import com.airline.service.driver.DriverInsightsService;
import com.airline.service.security.DocumentCrypto;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: TransferService.
 *
 * <p>Xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class TransferService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate jdbc;
  private final ObjectMapper json;
  private final DocumentCrypto crypto;
  private final AccountRepository accounts;
  private final FlightTransferSupport flightTransfers;
  private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
  private static final Set<String> ACTIVE = Set.of(
    "ACCEPTED",
    "EN_ROUTE",
    "ARRIVED",
    "IN_PROGRESS"
  );
  private static final Map<String, Integer> CAPACITY = Map.of(
    "SEDAN",
    3,
    "SUV",
    4,
    "MPV",
    6,
    "VAN",
    14
  );
  private static final Map<String, String> CITIES = Map.of(
    "HAN",
    "Hà Nội",
    "SGN",
    "TP. Hồ Chí Minh",
    "DAD",
    "Đà Nẵng",
    "PQC",
    "Phú Quốc",
    "DLI",
    "Đà Lạt"
  );

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public TransferService(
    JdbcTemplate j,
    ObjectMapper o,
    DocumentCrypto c,
    AccountRepository a,
    FlightTransferSupport flightTransfers
  ) {
    jdbc = j;
    json = o;
    crypto = c;
    accounts = a;
    this.flightTransfers = flightTransfers;
  }

  private ResponseStatusException error(HttpStatus status, String message) {
    return new ResponseStatusException(status, message);
  }

  private String encode(Object v) {
    try {
      return json.writeValueAsString(v);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private Map<String, Object> decode(String v) {
    try {
      return json.readValue(v, new TypeReference<Map<String, Object>>() {});
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private String str(Map<String, Object> p, String key) {
    return Objects.toString(p.get(key), "");
  }

  private int num(Map<String, Object> p, String key) {
    return ((Number) p.getOrDefault(key, 0)).intValue();
  }

  private String mask(String v) {
    return v.length() < 5
      ? "***"
      : v.substring(0, 3) + "***" + v.substring(v.length() - 2);
  }

  private String reason(String value) {
    if (value == null || value.strip().length() < 5) throw error(
      HttpStatus.BAD_REQUEST,
      "Cần ghi lý do ít nhất 5 ký tự."
    );
    return value.strip();
  }

  // All transfer/driver mutations use the same database lock. This also serializes
  // account suspension and acceptance across concurrent server requests.
  // Thực hiện thao tác lock trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public void lock() {
    jdbc.queryForList("SELECT id FROM transport_mutex WHERE id=1 FOR UPDATE");
  }

  private void enabled(long id) {
    if (
      !accounts
        .byId(id)
        .map(a -> a.enabled())
        .orElse(false)
    ) throw error(HttpStatus.FORBIDDEN, "Tài khoản không hoạt động.");
  }

  private void validateImage(String value, String label) {
    try {
      if (
        value == null ||
        value.length() > 2_100_000 ||
        !value.matches("^data:image/(png|jpeg);base64,[A-Za-z0-9+/=]+$")
      ) throw new IllegalArgumentException();
      byte[] bytes = Base64.getDecoder().decode(
        value.substring(value.indexOf(',') + 1)
      );
      if (bytes.length > 1_572_864) throw new IllegalArgumentException();
      try (
        var in = ImageIO.createImageInputStream(
          new java.io.ByteArrayInputStream(bytes)
        )
      ) {
        var readers = ImageIO.getImageReaders(in);
        if (!readers.hasNext()) throw new IllegalArgumentException();
        var reader = readers.next();
        try {
          reader.setInput(in);
          String format = reader.getFormatName();
          if (
            !Set.of("png", "jpeg", "jpg").contains(
              format.toLowerCase(Locale.ROOT)
            ) ||
            reader.getWidth(0) > 6000 ||
            reader.getHeight(0) > 6000 ||
            (long) reader.getWidth(0) * reader.getHeight(0) > 16_000_000L
          ) throw new IllegalArgumentException();
          if (reader.read(0) == null) throw new IllegalArgumentException();
        } finally {
          reader.dispose();
        }
      }
    } catch (Exception e) {
      throw error(
        HttpStatus.BAD_REQUEST,
        label + " phải là ảnh PNG/JPEG hợp lệ, tối đa 1,5 MB và 16 megapixel."
      );
    }
  }

  private void validLicense(Map<String, Object> d) {
    try {
      if (
        LocalDate.parse(str(d, "licenseExpiry")).isBefore(LocalDate.now(VN))
      ) throw new IllegalArgumentException();
    } catch (Exception e) {
      throw error(
        HttpStatus.FORBIDDEN,
        "Bằng lái đã hết hạn. Vui lòng cập nhật hồ sơ và chờ duyệt lại."
      );
    }
  }

  private Map<String, Object> eligible(long userId, boolean ready) {
    enabled(userId);
    var d = profile(userId, true);
    if (
      !"APPROVED".equals(d.get("status")) ||
      (ready && !Boolean.TRUE.equals(d.get("ready")))
    ) throw error(
      HttpStatus.FORBIDDEN,
      "Hồ sơ cần được duyệt" +
        (ready ? " và bật sẵn sàng nhận chuyến." : " để tiếp tục chuyến đi.")
    );
    validLicense(d);
    return d;
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Thực hiện thao tác apply trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> apply(long userId, DriverApplication r) {
    lock();
    enabled(userId);
    for (var item : List.of(
      Map.entry(r.profilePhoto(), "Ảnh đại diện"),
      Map.entry(r.citizenFront(), "CCCD mặt trước"),
      Map.entry(r.citizenBack(), "CCCD mặt sau"),
      Map.entry(r.licensePhoto(), "Ảnh bằng lái"),
      Map.entry(r.registrationPhoto(), "Ảnh đăng ký xe"),
      Map.entry(r.vehiclePhoto(), "Ảnh xe")
    ))
      validateImage(item.getKey(), item.getValue());
    try {
      if (
        LocalDate.parse(r.licenseExpiry()).isBefore(
          LocalDate.now(VN).plusDays(30)
        )
      ) throw new IllegalArgumentException();
      LocalDate dob = LocalDate.parse(r.dateOfBirth());
      if (
        dob.isAfter(LocalDate.now(VN).minusYears(18)) ||
        dob.isBefore(LocalDate.now(VN).minusYears(100))
      ) throw new IllegalArgumentException();
    } catch (Exception e) {
      throw error(
        HttpStatus.BAD_REQUEST,
        "Kiểm tra ngày sinh (18–100 tuổi) và bằng lái còn hạn ít nhất 30 ngày."
      );
    }
    if (r.passengerCapacity() > CAPACITY.get(r.vehicleType())) throw error(
      HttpStatus.BAD_REQUEST,
      "Số khách vượt sức chứa của loại xe đã chọn."
    );
    var current = profile(userId, true);
    if (Boolean.TRUE.equals(current.get("registered"))) {
      if (
        Set.of("PENDING", "SUSPENDED").contains(str(current, "status"))
      ) throw error(
        HttpStatus.CONFLICT,
        "Hồ sơ đang chờ duyệt hoặc bị tạm khóa. Vui lòng chờ admin xử lý."
      );
      if (num(current, "version") != r.version()) throw error(
        HttpStatus.CONFLICT,
        "Hồ sơ đã thay đổi. Hãy tải lại trang."
      );
      if (
        jdbc.queryForObject(
          "SELECT COUNT(*) FROM transfer_requests WHERE driver_id=? AND status IN ('ACCEPTED','EN_ROUTE','ARRIVED','IN_PROGRESS')",
          Integer.class,
          userId
        ) > 0
      ) throw error(
        HttpStatus.CONFLICT,
        "Hãy hoàn tất hoặc bàn giao các chuyến đang nhận trước khi sửa hồ sơ xe."
      );
    }
    String payload = crypto.encrypt(encode(r));
    if (!Boolean.TRUE.equals(current.get("registered"))) jdbc.update(
      "INSERT INTO driver_profiles(user_id,status,phone,vehicle_type,passenger_capacity,service_area,encrypted_payload) VALUES(?,'PENDING',?,?,?,?,?)",
      userId,
      r.phone(),
      r.vehicleType(),
      r.passengerCapacity(),
      r.serviceArea(),
      payload
    );
    else jdbc.update(
      "UPDATE driver_profiles SET status='PENDING',rejection_reason='',phone=?,vehicle_type=?,passenger_capacity=?,service_area=?,ready=FALSE,encrypted_payload=?,version=version+1,submitted_at=CURRENT_TIMESTAMP,reviewed_at=NULL,reviewed_by=NULL WHERE user_id=?",
      r.phone(),
      r.vehicleType(),
      r.passengerCapacity(),
      r.serviceArea(),
      payload,
      userId
    );
    notifyAdmins(
      "Hồ sơ tài xế mới",
      r.fullName() + " vừa gửi hồ sơ chờ duyệt.",
      "/admin/drivers"
    );
    return profile(userId, true);
  }

  // Thực hiện thao tác profile trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> profile(long id, boolean privateView) {
    return jdbc
      .query(
        "SELECT d.*,u.email,u.enabled FROM driver_profiles d JOIN app_users u ON u.id=d.user_id WHERE d.user_id=?",
        (rs, n) -> profileRow(rs, privateView),
        id
      )
      .stream()
      .findFirst()
      .orElse(Map.of("registered", false));
  }

  // Trạng thái tối thiểu cho điều hướng; không tải hay gửi giấy tờ tài xế.
  public Map<String, Object> driverAccess(long userId) {
    return jdbc.query("SELECT status FROM driver_profiles WHERE user_id=?",
      (rs, n) -> Map.<String, Object>of("registered", true,
        "status", rs.getString("status"),
        "approved", "APPROVED".equals(rs.getString("status"))), userId)
      .stream().findFirst().orElse(Map.of("registered", false, "approved", false));
  }

  private Map<String, Object> profileRow(ResultSet rs, boolean privateView)
    throws SQLException {
    var details = decode(crypto.decrypt(rs.getString("encrypted_payload")));
    // Explicit public allowlist: never serialize a private profile then delete fields.
    var p = new LinkedHashMap<String, Object>();
    p.put("name", details.get("fullName"));
    p.put("phone", rs.getString("phone"));
    p.put("vehicleType", rs.getString("vehicle_type"));
    p.put("passengerCapacity", rs.getInt("passenger_capacity"));
    for (String k : List.of(
      "plateNumber",
      "vehicleBrand",
      "vehicleModel",
      "vehicleColor",
      "profilePhoto"
    ))
      p.put(k, details.get(k));
    p.put("citizenIdMasked", mask(str(details, "citizenId")));
    p.put("stats", DriverInsightsService.stats(jdbc, rs.getLong("user_id")));
    if (privateView) {
      p.putAll(details);
      p.put("registered", true);
      p.put("userId", rs.getLong("user_id"));
      p.put("email", rs.getString("email"));
      p.put("enabled", rs.getBoolean("enabled"));
      p.put("status", rs.getString("status"));
      p.put("reason", rs.getString("rejection_reason"));
      p.put("serviceArea", rs.getString("service_area"));
      p.put("ready", rs.getBoolean("ready"));
      p.put("version", rs.getInt("version"));
      p.put("submittedAt", rs.getString("submitted_at"));
    }
    return p;
  }

  // Thực hiện thao tác adminProfiles trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public List<Map<String, Object>> adminProfiles() {
    return jdbc.query(
      "SELECT d.*,u.email,u.enabled FROM driver_profiles d JOIN app_users u ON u.id=d.user_id ORDER BY submitted_at DESC",
      (rs, n) -> profileRow(rs, true)
    );
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác review trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> review(
    long adminId,
    long userId,
    ReviewRequest r
  ) {
    lock();
    var d = profile(userId, true);
    if (!Boolean.TRUE.equals(d.get("registered"))) throw error(
      HttpStatus.NOT_FOUND,
      "Không tìm thấy hồ sơ tài xế."
    );
    if (num(d, "version") != r.version()) throw error(
      HttpStatus.CONFLICT,
      "Hồ sơ đã thay đổi. Hãy mở lại trước khi duyệt."
    );
    if ("APPROVED".equals(r.status())) {
      enabled(userId);
      validLicense(d);
      if (!r.phoneConfirmed()) throw error(
        HttpStatus.BAD_REQUEST,
        "Cần xác nhận đã liên hệ số điện thoại và đối chiếu giấy tờ."
      );
    } else reason(r.reason());
    jdbc.update(
      "UPDATE driver_profiles SET status=?,rejection_reason=?,ready=FALSE,reviewed_at=CURRENT_TIMESTAMP,reviewed_by=?,version=version+1 WHERE user_id=?",
      r.status(),
      r.reason() == null ? "" : r.reason().strip(),
      adminId,
      userId
    );
    var labels = Map.of(
      "APPROVED",
      "đã được duyệt",
      "NEEDS_INFO",
      "cần bổ sung",
      "REJECTED",
      "đã bị từ chối",
      "SUSPENDED",
      "đã bị tạm khóa"
    );
    notify(
      userId,
      "Cập nhật hồ sơ tài xế",
      "Hồ sơ của bạn " +
        labels.get(r.status()) +
        ". " +
        Objects.toString(r.reason(), ""),
      "/driver/register"
    );
    if (!"APPROVED".equals(r.status())) flagDriverTrips(userId);
    DriverInsightsService.log(
      jdbc,
      userId,
      null,
      "PROFILE",
      "Hồ sơ " + labels.get(r.status())
    );
    return profile(userId, true);
  }

  // Called within AccountService's transaction, after taking lock().
  // Thực hiện thao tác accountDisabled trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public void accountDisabled(long id) {
    jdbc.update("UPDATE driver_profiles SET ready=FALSE WHERE user_id=?", id);
    flagDriverTrips(id);
  }

  private void flagDriverTrips(long id) {
    for (var o : jdbc.queryForList(
      "SELECT id,customer_id FROM transfer_requests WHERE driver_id=? AND status IN ('ACCEPTED','EN_ROUTE','ARRIVED','IN_PROGRESS')",
      id
    )) {
      long tripId = ((Number) o.get("ID")).longValue();
      notifyAdmins(
        "Chuyến #" + tripId + " cần xử lý",
        "Tài xế không còn đủ điều kiện. Hãy liên hệ khách và tài xế để đổi xe hoặc hủy chuyến.",
        "/admin/transfers"
      );
      notify(
        ((Number) o.get("CUSTOMER_ID")).longValue(),
        "Chuyến #" + tripId + " cần hỗ trợ",
        "Admin đang cần xác nhận lại tài xế. Chuyến chưa có xe thay thế; vui lòng chờ cập nhật.",
        "/transfers/" + tripId
      );
    }
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác ready trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> ready(long id, ReadyRequest r) {
    lock();
    eligible(id, false);
    jdbc.update(
      "UPDATE driver_profiles SET ready=? WHERE user_id=?",
      r.ready(),
      id
    );
    DriverInsightsService.log(
      jdbc,
      id,
      null,
      "AVAILABILITY",
      r.ready() ? "Bật sẵn sàng nhận chuyến" : "Tạm nghỉ nhận chuyến"
    );
    return profile(id, true);
  }

  // Thực hiện thao tác rates trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> rates() {
    return jdbc.queryForObject(
      "SELECT * FROM transfer_rates WHERE id=1",
      (rs, n) -> {
        var p = new LinkedHashMap<String, Object>();
        for (String k : List.of(
          "sedan",
          "suv",
          "mpv",
          "van",
          "han",
          "sgn",
          "dad",
          "pqc",
          "dli"
        ))
          p.put(k, rs.getLong(k));
        for (String vehicle : List.of("sedan", "suv", "mpv", "van"))
          p.put(vehicle + "PerKm", rs.getLong(vehicle + "_per_km"));
        p.put("regions", TransferRoutes.REGIONS);
        p.put("distanceSource", "DEMO_ROUTE_TABLE");
        p.put("childSeat", rs.getLong("child_seat"));
        p.put("extraLuggage", rs.getLong("extra_luggage"));
        p.put("version", rs.getInt("version"));
        return p;
      }
    );
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác updateRates trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> updateRates(RatesRequest r) {
    lock();
    if (
      jdbc.update(
        "UPDATE transfer_rates SET sedan_per_km=?,suv_per_km=?,mpv_per_km=?,van_per_km=?,sedan=?,suv=?,mpv=?,van=?,han=?,sgn=?,dad=?,pqc=?,dli=?,child_seat=?,extra_luggage=?,version=version+1 WHERE id=1 AND version=?",
        r.sedanPerKm(),
        r.suvPerKm(),
        r.mpvPerKm(),
        r.vanPerKm(),
        r.sedan(),
        r.suv(),
        r.mpv(),
        r.van(),
        r.han(),
        r.sgn(),
        r.dad(),
        r.pqc(),
        r.dli(),
        r.childSeat(),
        r.extraLuggage(),
        r.version()
      ) != 1
    ) throw error(HttpStatus.CONFLICT, "Bảng giá đã thay đổi. Hãy tải lại.");
    return rates();
  }

  // Thực hiện thao tác flightTickets trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Object flightTickets(long user) {
    return flightTransfers.tickets(user);
  }

  /** Rules describe this demo fleet, not a trained ML model or a live vehicle assignment. */
  private Map<String, Object> linkedQuote(
    long user,
    com.airline.dto.transfer.TransferDtos.FlightTransferRequest r,
    boolean submit
  ) {
    var ticket = flightTransfers.ticket(user, r.bookingId());
    var currentRates = rates();
    int rateVersion = num(currentRates, "version");
    if (
      submit &&
      (r.rateVersion() == null ||
        r.flightVersion() == null ||
        r.flightId() == null ||
        r.flightId().longValue() !=
          ((Number) ticket.get("flightId")).longValue() ||
        r.rateVersion() != rateVersion ||
        r.flightVersion().longValue() !=
          ((Number) ticket.get("flightVersion")).longValue())
    ) throw error(
      HttpStatus.CONFLICT,
      "Lịch bay hoặc bảng giá đã thay đổi. Hãy xem lại gợi ý trước khi xác nhận."
    );
    int luggageUnits = 2 * r.largeLuggage() + r.smallLuggage();
    var luggageLimits = Map.of("SEDAN", 4, "SUV", 6, "MPV", 8, "VAN", 20);
    var options = new ArrayList<Map<String, Object>>();
    for (String type : List.of("SEDAN", "SUV", "MPV", "VAN")) {
      if (
        num(ticket, "passengers") > CAPACITY.get(type) ||
        luggageUnits > luggageLimits.get(type)
      ) continue;
      var plan = flightTransfers.plan(ticket, r, rateVersion, type, submit);
      var option = new LinkedHashMap<String, Object>(quote(plan.request()));
      option.put("vehicleType", type);
      option.put("passengerCapacity", CAPACITY.get(type));
      option.put("luggageUnits", luggageLimits.get(type));
      options.add(option);
    }
    if (options.isEmpty()) throw error(
      HttpStatus.BAD_REQUEST,
      "Chưa có loại xe đủ chỗ và hành lý theo cấu hình đội xe. Vui lòng giảm hành lý hoặc liên hệ hỗ trợ bố trí nhiều xe."
    );
    options.sort(
      Comparator.comparingLong(o -> ((Number) o.get("total")).longValue())
    );
    String recommended = options.get(0).get("vehicleType").toString();
    String selected = r.vehicleType() == null ? recommended : r.vehicleType();
    var selectedOption = options
      .stream()
      .filter(o -> selected.equals(o.get("vehicleType")))
      .findFirst()
      .orElseThrow(() ->
        error(
          HttpStatus.BAD_REQUEST,
          "Loại xe đã chọn không đủ chỗ hoặc hành lý. Hãy chọn xe trong danh sách gợi ý."
        )
      );
    var plan = flightTransfers.plan(ticket, r, rateVersion, selected, submit);
    var result = new LinkedHashMap<String, Object>();
    result.put("ticket", ticket);
    result.put("form", plan.request());
    result.put("flightSnapshot", plan.snapshot());
    result.put("fare", selectedOption);
    result.put("flightVersion", ticket.get("flightVersion"));
    result.put("rateVersion", rateVersion);
    result.put(
      "recommendation",
      Map.of(
        "method",
        "RULE_BASED_V1",
        "recommendedVehicle",
        recommended,
        "selectedVehicle",
        selected,
        "luggageUnits",
        luggageUnits,
        "options",
        options,
        "reason",
        "Xe đủ số khách và hành lý, ưu tiên tổng giá thấp nhất. 1 vali lớn = 2 đơn vị, 1 hành lý nhỏ = 1 đơn vị theo cấu hình demo."
      )
    );
    return result;
  }

  // Thực hiện thao tác previewFromFlight trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Object previewFromFlight(
    long user,
    com.airline.dto.transfer.TransferDtos.FlightTransferRequest r
  ) {
    return linkedQuote(user, r, false);
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác saveFromFlight trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> saveFromFlight(
    long user,
    Long editId,
    Integer version,
    com.airline.dto.transfer.TransferDtos.FlightTransferRequest r
  ) {
    lock();
    enabled(user);
    if (editId != null) {
      var existing = order(editId);
      owner(existing, user);
      if (
        !"WAITING_DRIVER".equals(existing.get("STATUS")) ||
        version == null ||
        version != num(existing, "VERSION")
      ) throw error(
        HttpStatus.CONFLICT,
        "Chỉ sửa chuyến đang chờ tài xế và chưa thay đổi. Hãy tải lại."
      );
    }
    var duplicates = jdbc.queryForList(
      "SELECT id FROM transfer_requests WHERE customer_id=? AND booking_id=? AND direction=? AND status<>'CANCELLED' AND id<>?",
      user,
      r.bookingId(),
      r.direction(),
      editId == null ? -1 : editId
    );
    if (!duplicates.isEmpty()) throw error(
      HttpStatus.CONFLICT,
      "Chặng vé này đã có yêu cầu xe cùng chiều #" +
        duplicates.get(0).get("ID") +
        ". Hãy theo dõi hoặc sửa yêu cầu hiện có."
    );
    var preview = linkedQuote(user, r, true);
    var values = bookingValues((TransferCreate) preview.get("form"));
    values.put("booking_id", r.bookingId());
    values.put("flight_snapshot", encode(preview.get("flightSnapshot")));
    values.put("vehicle_recommendation", encode(preview.get("recommendation")));
    long id;
    if (editId == null) {
      values.put("customer_id", user);
      values.put("pickup_code_hash", "NOT_REQUIRED");
      id = new SimpleJdbcInsert(jdbc)
        .withTableName("transfer_requests")
        .usingColumns(values.keySet().toArray(String[]::new))
        .usingGeneratedKeyColumns("id")
        .executeAndReturnKey(values)
        .longValue();
    } else {
      id = editId;
      var args = new ArrayList<Object>(values.values());
      args.add(id);
      jdbc.update(
        "UPDATE transfer_requests SET " +
          String.join(
            ",",
            values
              .keySet()
              .stream()
              .map(k -> k + "=?")
              .toList()
          ) +
          ",version=version+1,updated_at=CURRENT_TIMESTAMP WHERE id=?",
        args.toArray()
      );
    }
    notify(
      user,
      editId == null ? "Đã đặt xe theo vé máy bay" : "Đã cập nhật xe theo vé",
      "Yêu cầu #" +
        id +
        " đã lấy lịch và số khách từ vé. Theo dõi để biết tài xế nhận chuyến.",
      "/transfers/" + id
    );
    return trip(id, "CUSTOMER");
  }

  private String flightIssue(Map<String, Object> o) {
    if (
      !(o.get("BOOKING_ID") instanceof Number booking) ||
      o.get("FLIGHT_SNAPSHOT") == null
    ) return "";
    return flightTransfers.changedReason(
      ((Number) o.get("CUSTOMER_ID")).longValue(),
      booking.longValue(),
      decode(o.get("FLIGHT_SNAPSHOT").toString())
    );
  }

  private Map<String, Object> quote(TransferCreate r) {
    var route = TransferRoutes.resolve(
      r.pickupRegion(),
      r.airport(),
      r.routeId()
    );
    var p = rates();
    if (
      r.rateVersion() == null || num(p, "version") != r.rateVersion()
    ) throw error(
      HttpStatus.CONFLICT,
      "Bảng giá đã thay đổi. Hãy tải lại để xem giá mới trước khi đặt."
    );
    long perKm = (
      (Number) p.get(r.vehicleType().toLowerCase(Locale.ROOT) + "PerKm")
    ).longValue();
    long distanceFare = route
      .distanceKm()
      .multiply(BigDecimal.valueOf(perKm))
      .setScale(0, RoundingMode.HALF_UP)
      .longValueExact();
    long airportFee = (
      (Number) p.get(r.airport().toLowerCase(Locale.ROOT))
    ).longValue();
    long childFee = r.childSeat() ? num(p, "childSeat") : 0;
    long luggageFee = r.largeLuggage() > 4 ? num(p, "extraLuggage") : 0;
    var quote = new LinkedHashMap<String, Object>();
    quote.put("distanceKm", route.distanceKm());
    quote.put("routeName", route.name());
    quote.put("perKm", perKm);
    quote.put("distanceFare", distanceFare);
    quote.put("airportFee", airportFee);
    quote.put("childSeatFee", childFee);
    quote.put("luggageFee", luggageFee);
    quote.put("total", distanceFare + airportFee + childFee + luggageFee);
    quote.put("rateVersion", r.rateVersion());
    quote.put("distanceSource", "DEMO_ROUTE_TABLE");
    return quote;
  }

  private Map<String, Object> bookingValues(TransferCreate r) {
    LocalDate date;
    LocalTime time;
    try {
      date = LocalDate.parse(r.pickupDate());
      time = LocalTime.parse(r.pickupTime());
    } catch (Exception e) {
      throw error(HttpStatus.BAD_REQUEST, "Ngày hoặc giờ đón không hợp lệ.");
    }
    if (
      LocalDateTime.of(date, time).isBefore(LocalDateTime.now(VN).plusHours(2))
    ) throw error(
      HttpStatus.BAD_REQUEST,
      "Vui lòng đặt xe trước ít nhất 2 giờ (giờ Việt Nam)."
    );
    if (
      "FROM_AIRPORT".equals(r.direction()) &&
      (r.flightCode() == null ||
        !r.flightCode().matches("[A-Za-z0-9]{2,4}[ -]?[0-9]{2,5}"))
    ) throw error(
      HttpStatus.BAD_REQUEST,
      "Đón tại sân bay cần mã chuyến bay hợp lệ."
    );
    if (r.passengers() > CAPACITY.get(r.vehicleType())) throw error(
      HttpStatus.BAD_REQUEST,
      "Loại xe không đủ chỗ cho số hành khách."
    );
    if (
      r.pickupAddress().strip().equalsIgnoreCase(r.dropoffAddress().strip())
    ) throw error(
      HttpStatus.BAD_REQUEST,
      "Điểm đón và điểm trả phải khác nhau."
    );
    var v = new LinkedHashMap<String, Object>();
    v.put("direction", r.direction());
    v.put("airport", r.airport());
    v.put("pickup_date", date);
    v.put("pickup_time", time);
    v.put("pickup_address", r.pickupAddress().strip());
    v.put("dropoff_address", r.dropoffAddress().strip());
    v.put(
      "flight_code",
      Objects.toString(r.flightCode(), "").strip().toUpperCase(Locale.ROOT)
    );
    v.put("passengers", r.passengers());
    v.put("large_luggage", r.largeLuggage());
    v.put("small_luggage", r.smallLuggage());
    v.put("vehicle_type", r.vehicleType());
    v.put("contact_name", r.contactName().strip());
    v.put("contact_phone", r.contactPhone().strip());
    v.put("child_seat", r.childSeat());
    v.put("note", Objects.toString(r.note(), "").strip());
    var fare = quote(r);
    v.put("pickup_region", r.pickupRegion());
    v.put("route_id", r.routeId());
    v.put("distance_km", fare.get("distanceKm"));
    v.put("fare_snapshot", encode(fare));
    v.put("price", fare.get("total"));
    return v;
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Kiểm tra đầu vào và tạo bản ghi nghiệp vụ mới.
  public Map<String, Object> create(long userId, TransferCreate r) {
    lock();
    enabled(userId);
    var v = bookingValues(r);
    v.put("customer_id", userId);
    v.put("pickup_code_hash", "NOT_REQUIRED");
    long id = new SimpleJdbcInsert(jdbc)
      .withTableName("transfer_requests")
      .usingColumns(v.keySet().toArray(String[]::new))
      .usingGeneratedKeyColumns("id")
      .executeAndReturnKey(v)
      .longValue();
    notify(
      userId,
      "Đã tạo yêu cầu đưa đón",
      "Yêu cầu #" +
        id +
        " đang tìm tài xế trong khu vực đón. Tài xế sẽ xác nhận khi khách đã lên xe, không cần mã đón.",
      "/transfers/" + id
    );
    return trip(id, "CUSTOMER");
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác edit trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> edit(
    long userId,
    long id,
    int version,
    TransferCreate r
  ) {
    lock();
    var o = order(id);
    owner(o, userId);
    if (
      !"WAITING_DRIVER".equals(o.get("STATUS")) || num(o, "VERSION") != version
    ) throw error(
      HttpStatus.CONFLICT,
      "Chỉ sửa yêu cầu đang tìm tài xế và chưa thay đổi. Hãy tải lại."
    );
    if (o.get("BOOKING_ID") != null) throw error(
      HttpStatus.CONFLICT,
      "Yêu cầu này gắn với vé. Hãy sửa qua biểu mẫu đặt xe theo vé."
    );
    var v = bookingValues(r);
    var args = new ArrayList<Object>(v.values());
    args.add(id);
    jdbc.update(
      "UPDATE transfer_requests SET " +
        String.join(
          ",",
          v
            .keySet()
            .stream()
            .map(k -> k + "=?")
            .toList()
        ) +
        ",version=version+1,updated_at=CURRENT_TIMESTAMP WHERE id=?",
      args.toArray()
    );
    return trip(id, "CUSTOMER");
  }

  // Thực hiện thao tác customerTrip trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> customerTrip(long userId, long id) {
    var o = order(id);
    owner(o, userId);
    return trip(id, "CUSTOMER");
  }

  // Thực hiện thao tác customerTrips trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public List<Map<String, Object>> customerTrips(long id) {
    return jdbc.query(
      "SELECT * FROM transfer_requests WHERE customer_id=? ORDER BY created_at DESC",
      (rs, n) -> tripRow(rs, "CUSTOMER"),
      id
    );
  }

  // Thực hiện thao tác driverTrips trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public List<Map<String, Object>> driverTrips(long id) {
    return jdbc.query(
      "SELECT * FROM transfer_requests WHERE driver_id=? ORDER BY pickup_date DESC,pickup_time DESC",
      (rs, n) -> tripRow(rs, "DRIVER"),
      id
    );
  }

  // Thực hiện thao tác adminTrips trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public List<Map<String, Object>> adminTrips() {
    return jdbc.query(
      "SELECT * FROM transfer_requests ORDER BY created_at DESC",
      (rs, n) -> tripRow(rs, "ADMIN")
    );
  }

  private LocalDateTime when(Map<String, Object> o) {
    return LocalDateTime.of(
      LocalDate.parse(str(o, "PICKUP_DATE")),
      LocalTime.parse(str(o, "PICKUP_TIME"))
    );
  }

  private boolean clash(long id, LocalDateTime requested) {
    return jdbc
      .query(
        "SELECT pickup_date,pickup_time FROM transfer_requests WHERE driver_id=? AND status IN ('ACCEPTED','EN_ROUTE','ARRIVED','IN_PROGRESS')",
        (rs, n) ->
          LocalDateTime.of(
            rs.getObject(1, LocalDate.class),
            rs.getObject(2, LocalTime.class)
          ),
        id
      )
      .stream()
      .anyMatch(
        t -> Math.abs(Duration.between(t, requested).toMinutes()) < 180
      );
  }

  private List<String> mismatchReasons(
    Map<String, Object> d,
    Map<String, Object> o
  ) {
    var reasons = new ArrayList<String>();
    String flightIssue = flightIssue(o);
    if (!flightIssue.isEmpty()) reasons.add(flightIssue);
    Object region =
      o.get("PICKUP_REGION") == null
        ? o.get("AIRPORT")
        : o.get("PICKUP_REGION");
    if (!str(d, "serviceArea").equals(region)) reasons.add(
      "Điểm đón nằm ngoài vùng hoạt động của bạn."
    );
    if (!str(d, "vehicleType").equals(o.get("VEHICLE_TYPE"))) reasons.add(
      "Khách chọn xe " +
        o.get("VEHICLE_TYPE") +
        ", hồ sơ của bạn là " +
        d.get("vehicleType") +
        ". Cần đúng loại xe khách đã đặt."
    );
    if (num(d, "passengerCapacity") < num(o, "PASSENGERS")) reasons.add(
      "Số khách vượt sức chứa xe của bạn."
    );
    int luggageNeeded =
      o.get("BOOKING_ID") == null
        ? num(o, "LARGE_LUGGAGE")
        : (2 * num(o, "LARGE_LUGGAGE") + num(o, "SMALL_LUGGAGE") + 1) / 2;
    if (num(d, "luggageCapacity") < luggageNeeded) reasons.add(
      "Hành lý vượt khả năng chở đã đăng ký của xe."
    );
    if (
      Boolean.TRUE.equals(o.get("CHILD_SEAT")) &&
      !Boolean.TRUE.equals(d.get("hasChildSeat"))
    ) reasons.add("Khách cần ghế trẻ em nhưng xe chưa đăng ký trang bị này.");
    return reasons;
  }

  // Thực hiện thao tác opportunities trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> opportunities(long id) {
    Map<String, Object> d;
    try {
      d = eligible(id, false);
    } catch (ResponseStatusException e) {
      return Map.of(
        "available",
        List.of(),
        "unavailable",
        List.of(),
        "message",
        Objects.toString(e.getReason(), "Chưa thể nhận chuyến.")
      );
    }
    var available = new ArrayList<Map<String, Object>>();
    var unavailable = new ArrayList<Map<String, Object>>();
    for (var o : jdbc.queryForList(
      "SELECT t.* FROM transfer_requests t JOIN app_users u ON u.id=t.customer_id WHERE t.status='WAITING_DRIVER' AND t.customer_id<>? AND u.enabled=TRUE AND COALESCE(t.pickup_region,t.airport)=? ORDER BY t.pickup_date,t.pickup_time,t.id",
      id,
      d.get("serviceArea")
    )) {
      var reasons = mismatchReasons(d, o);
      if (!Boolean.TRUE.equals(d.get("ready"))) reasons.add(
        "Bạn đang tạm nghỉ. Bật sẵn sàng để nhận chuyến."
      );
      if (!when(o).isAfter(LocalDateTime.now(VN))) reasons.add(
        "Đã qua giờ đón. Khách cần cập nhật lịch trước khi nhận."
      );
      else if (clash(id, when(o))) reasons.add(
        "Trùng lịch: bạn đã có chuyến khác trong khoảng 3 giờ của giờ đón này."
      );
      var item = trip(((Number) o.get("ID")).longValue(), "AVAILABLE");
      item.put("canAccept", reasons.isEmpty());
      item.put("unavailableReasons", reasons);
      (reasons.isEmpty() ? available : unavailable).add(item);
    }
    return Map.of(
      "available",
      available,
      "unavailable",
      unavailable,
      "message",
      Boolean.TRUE.equals(d.get("ready"))
        ? ""
        : "Bạn đang tạm nghỉ. Bật sẵn sàng nhận chuyến để tiếp tục."
    );
  }

  @SuppressWarnings("unchecked")
  // Thực hiện thao tác available trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public List<Map<String, Object>> available(long id) {
    return (List<Map<String, Object>>) opportunities(id).get("available");
  }

  private Map<String, Object> order(long id) {
    return jdbc
      .queryForList("SELECT * FROM transfer_requests WHERE id=?", id)
      .stream()
      .findFirst()
      .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy chuyến."));
  }

  private void owner(Map<String, Object> o, long id) {
    if (((Number) o.get("CUSTOMER_ID")).longValue() != id) throw error(
      HttpStatus.NOT_FOUND,
      "Không tìm thấy chuyến của bạn."
    );
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Nhận/chấp nhận đối tượng khi trạng thái và quyền hiện tại cho phép.
  public Map<String, Object> accept(long driverId, long id) {
    lock();
    var d = eligible(driverId, true);
    var o = order(id);
    if (!"WAITING_DRIVER".equals(o.get("STATUS"))) throw error(
      HttpStatus.CONFLICT,
      "Chuyến đã có tài xế khác nhận hoặc đã hủy."
    );
    if (((Number) o.get("CUSTOMER_ID")).longValue() == driverId) throw error(
      HttpStatus.CONFLICT,
      "Bạn không thể nhận chuyến do chính mình đặt."
    );
    enabled(((Number) o.get("CUSTOMER_ID")).longValue());
    var reasons = mismatchReasons(d, o);
    if (!reasons.isEmpty()) throw error(
      HttpStatus.CONFLICT,
      String.join(" ", reasons)
    );
    if (!when(o).isAfter(LocalDateTime.now(VN))) throw error(
      HttpStatus.CONFLICT,
      "Đã qua giờ đón; không thể nhận chuyến."
    );
    if (clash(driverId, when(o))) throw error(
      HttpStatus.CONFLICT,
      "Bạn đã có chuyến khác trong khoảng 3 giờ này."
    );
    jdbc.update(
      "UPDATE transfer_requests SET driver_id=?,driver_snapshot=?,status='ACCEPTED',accepted_at=CURRENT_TIMESTAMP,updated_at=CURRENT_TIMESTAMP,version=version+1,cancel_reason='' WHERE id=?",
      driverId,
      encode(profile(driverId, false)),
      id
    );
    notify(
      ((Number) o.get("CUSTOMER_ID")).longValue(),
      "Đăng ký xe đưa đón thành công",
      "Tài xế " +
        d.get("fullName") +
        " đã nhận chuyến #" +
        id +
        ". Xem thông tin xe và tài xế trong chi tiết chuyến.",
      "/transfers/" + id
    );
    notify(
      driverId,
      "Đã nhận chuyến #" + id,
      "Thông tin liên hệ và địa chỉ chi tiết đã được mở cho bạn.",
      "/driver/jobs"
    );
    DriverInsightsService.log(
      jdbc,
      driverId,
      id,
      "ACCEPTED",
      "Đã nhận chuyến #" + id
    );
    return trip(id, "DRIVER");
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác updateStatus trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> updateStatus(
    long driverId,
    long id,
    StatusRequest r
  ) {
    lock();
    eligible(driverId, false);
    var o = order(id);
    if (
      !(o.get("DRIVER_ID") instanceof Number d) || d.longValue() != driverId
    ) throw error(
      HttpStatus.NOT_FOUND,
      "Không tìm thấy chuyến được phân công."
    );
    String current = str(o, "STATUS");
    if ("CANCELLED".equals(r.status())) {
      if (
        !Set.of("ACCEPTED", "EN_ROUTE", "ARRIVED").contains(current)
      ) throw error(
        HttpStatus.CONFLICT,
        "Không thể hủy ở trạng thái hiện tại."
      );
      reopen(o, reason(r.reason()));
      return Map.of("id", id, "status", "WAITING_DRIVER");
    }
    if (!"COMPLETED".equals(r.status())) {
      String issue = flightIssue(o);
      if (!issue.isEmpty()) throw error(HttpStatus.CONFLICT, issue);
    }
    if (
      !r
        .status()
        .equals(
          Map.of(
            "ACCEPTED",
            "EN_ROUTE",
            "EN_ROUTE",
            "ARRIVED",
            "ARRIVED",
            "IN_PROGRESS",
            "IN_PROGRESS",
            "COMPLETED"
          ).get(current)
        )
    ) throw error(
      HttpStatus.CONFLICT,
      "Không thể chuyển trạng thái từ " + current + " sang " + r.status() + "."
    );
    jdbc.update(
      "UPDATE transfer_requests SET status=?,version=version+1,updated_at=CURRENT_TIMESTAMP WHERE id=?",
      r.status(),
      id
    );
    String msg = Map.of(
      "EN_ROUTE",
      "Tài xế đang đến điểm đón.",
      "ARRIVED",
      "Tài xế đã đến điểm đón.",
      "IN_PROGRESS",
      "Khách đã lên xe; chuyến đi bắt đầu.",
      "COMPLETED",
      "Chuyến đưa đón đã hoàn thành. Bạn có thể thanh toán và đánh giá tài xế, chất lượng chuyến đi."
    ).get(r.status());
    DriverInsightsService.log(jdbc, driverId, id, r.status(), msg);
    notify(
      ((Number) o.get("CUSTOMER_ID")).longValue(),
      "Cập nhật chuyến #" + id,
      msg,
      "/transfers/" + id
    );
    return trip(id, "DRIVER");
  }

  private void reopen(Map<String, Object> o, String why) {
    long id = ((Number) o.get("ID")).longValue();
    if (!when(o).isAfter(LocalDateTime.now(VN))) throw error(
      HttpStatus.CONFLICT,
      "Đã quá giờ đón. Hãy hủy và tạo yêu cầu mới."
    );
    jdbc.update(
      "UPDATE transfer_requests SET driver_id=NULL,driver_snapshot=NULL,status='WAITING_DRIVER',cancel_reason=?,accepted_at=NULL,pickup_code_encrypted=NULL,code_attempts=0,code_locked_until=NULL,version=version+1,updated_at=CURRENT_TIMESTAMP WHERE id=?",
      why,
      id
    );
    notify(
      ((Number) o.get("CUSTOMER_ID")).longValue(),
      "Đang tìm tài xế thay thế",
      "Chuyến #" +
        id +
        " được mở lại. Chưa có xe thay thế. Lý do: " +
        why +
        ".",
      "/transfers/" + id
    );
    if (
      o.get("DRIVER_ID") instanceof Number previous
    ) DriverInsightsService.log(
      jdbc,
      previous.longValue(),
      id,
      "RELEASED",
      "Bàn giao chuyến: " + why
    );
    if (o.get("DRIVER_ID") instanceof Number d) notify(
      d.longValue(),
      "Đã bàn giao chuyến #" + id,
      why,
      "/driver/jobs"
    );
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác cancelCustomer trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> cancelCustomer(
    long id,
    long tripId,
    CancelRequest r
  ) {
    lock();
    var o = order(tripId);
    owner(o, id);
    if (
      !Set.of("WAITING_DRIVER", "ACCEPTED").contains(str(o, "STATUS"))
    ) throw error(
      HttpStatus.CONFLICT,
      "Tài xế đang phục vụ. Vui lòng liên hệ admin để xử lý."
    );
    cancel(o, reason(r.reason()));
    return trip(tripId, "CUSTOMER");
  }

  private void cancel(Map<String, Object> o, String why) {
    long id = ((Number) o.get("ID")).longValue();
    if (
      o.get("DRIVER_ID") instanceof Number previous
    ) DriverInsightsService.log(
      jdbc,
      previous.longValue(),
      id,
      "CANCELLED",
      "Hủy chuyến: " + why
    );
    jdbc.update(
      "UPDATE transfer_requests SET status='CANCELLED',cancel_reason=?,version=version+1,updated_at=CURRENT_TIMESTAMP WHERE id=?",
      why,
      id
    );
    notify(
      ((Number) o.get("CUSTOMER_ID")).longValue(),
      "Đã hủy chuyến #" + id,
      why,
      "/transfers/" + id
    );
    if (o.get("DRIVER_ID") instanceof Number d) notify(
      d.longValue(),
      "Đã hủy chuyến #" + id,
      why,
      "/driver/jobs"
    );
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác resolve trong phạm vi xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón.
  public Map<String, Object> resolve(long id, ResolveRequest r) {
    lock();
    var o = order(id);
    String status = str(o, "STATUS");
    if (num(o, "VERSION") != r.version()) throw error(
      HttpStatus.CONFLICT,
      "Chuyến đã thay đổi. Hãy tải lại trước khi xử lý."
    );
    if (Set.of("COMPLETED", "CANCELLED").contains(status)) throw error(
      HttpStatus.CONFLICT,
      "Chuyến đã kết thúc."
    );
    if ("REOPEN".equals(r.action())) {
      if ("IN_PROGRESS".equals(status)) throw error(
        HttpStatus.CONFLICT,
        "Khách đang trên xe; cần liên hệ hai bên và kết thúc/hủy trước khi đặt xe khác."
      );
      reopen(o, reason(r.reason()));
    } else cancel(o, reason(r.reason()));
    return trip(id, "ADMIN");
  }

  private Map<String, Object> trip(long id, String view) {
    return jdbc.queryForObject(
      "SELECT * FROM transfer_requests WHERE id=?",
      (rs, n) -> tripRow(rs, view),
      id
    );
  }

  private Map<String, Object> tripRow(ResultSet rs, String view)
    throws SQLException {
    var m = new LinkedHashMap<String, Object>();
    long id = rs.getLong("id");
    Long driver = rs.getObject("driver_id", Long.class);
    m.put("id", id);
    m.put("direction", rs.getString("direction"));
    m.put("airport", rs.getString("airport"));
    m.put(
      "pickupRegion",
      Objects.toString(rs.getString("pickup_region"), rs.getString("airport"))
    );
    m.put("routeId", rs.getString("route_id"));
    m.put("distanceKm", rs.getBigDecimal("distance_km"));
    m.put(
      "fare",
      rs.getString("fare_snapshot") == null
        ? null
        : decode(rs.getString("fare_snapshot"))
    );
    m.put("pickupDate", rs.getString("pickup_date"));
    m.put("pickupTime", rs.getString("pickup_time"));
    m.put("passengers", rs.getInt("passengers"));
    m.put("largeLuggage", rs.getInt("large_luggage"));
    m.put("smallLuggage", rs.getInt("small_luggage"));
    m.put("vehicleType", rs.getString("vehicle_type"));
    m.put("childSeat", rs.getBoolean("child_seat"));
    m.put("price", rs.getLong("price"));
    m.put("status", rs.getString("status"));
    if ("AVAILABLE".equals(view)) {
      String city = CITIES.get(rs.getString("airport"));
      boolean from = "FROM_AIRPORT".equals(rs.getString("direction"));
      m.put(
        "pickupArea",
        from ? "Sân bay " + rs.getString("airport") : "Nội thành " + city
      );
      m.put(
        "dropoffArea",
        from ? "Nội thành " + city : "Sân bay " + rs.getString("airport")
      );
      return m;
    }
    Long booking = rs.getObject("booking_id", Long.class);
    m.put("bookingId", booking);
    String flightWarning = "";
    if (booking != null && rs.getString("flight_snapshot") != null) {
      var snapshot = decode(rs.getString("flight_snapshot"));
      m.put("flightSnapshot", snapshot);
      if (
        !Set.of("COMPLETED", "CANCELLED").contains(rs.getString("status"))
      ) flightWarning = flightTransfers.changedReason(
        rs.getLong("customer_id"),
        booking,
        snapshot
      );
      m.put("flightWarning", flightWarning);
      m.put(
        "vehicleRecommendation",
        rs.getString("vehicle_recommendation") == null
          ? null
          : decode(rs.getString("vehicle_recommendation"))
      );
    }
    m.put(
      "needsAttention",
      !flightWarning.isEmpty() && !"IN_PROGRESS".equals(rs.getString("status"))
    );
    m.put("customerId", rs.getLong("customer_id"));
    m.put("driverId", driver);
    m.put("version", rs.getInt("version"));
    m.put("createdAt", rs.getString("created_at"));
    m.put("cancelReason", rs.getString("cancel_reason"));
    m.put("pickupAddress", rs.getString("pickup_address"));
    m.put("dropoffAddress", rs.getString("dropoff_address"));
    m.put("flightCode", rs.getString("flight_code"));
    m.put("contactName", rs.getString("contact_name"));
    m.put("contactPhone", rs.getString("contact_phone"));
    m.put("note", rs.getString("note"));
    if (driver != null) {
      m.put(
        "driver",
        rs.getString("driver_snapshot") == null
          ? profile(driver, false)
          : decode(rs.getString("driver_snapshot"))
      );
      boolean attention = false;
      if (ACTIVE.contains(rs.getString("status"))) try {
        eligible(driver, false);
      } catch (ResponseStatusException e) {
        attention = true;
      }
      m.put(
        "needsAttention",
        attention ||
          (!flightWarning.isEmpty() &&
            !"IN_PROGRESS".equals(rs.getString("status")))
      );
    }
    return m;
  }

  private void notify(long userId, String title, String message, String link) {
    jdbc.update(
      "INSERT INTO app_notifications(user_id,title,message,link,category) VALUES(?,?,?,?,?)",
      userId,
      title,
      message,
      link,
      link.contains("driver")
        ? "DRIVER"
        : link.contains("transfer")
          ? "TRANSFER"
          : "SYSTEM"
    );
  }

  private void notifyAdmins(String title, String message, String link) {
    for (Long id : jdbc.queryForList(
      "SELECT id FROM app_users WHERE role='ADMIN' AND enabled=TRUE",
      Long.class
    ))
      notify(id, title, message, link);
  }
}
