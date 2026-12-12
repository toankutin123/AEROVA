package com.airline.service.transfer;

import static com.airline.service.common.CommerceSupport.*;
import static org.springframework.http.HttpStatus.*;

import com.airline.dto.transfer.TransferDtos.FlightTransferRequest;
import com.airline.dto.transfer.TransferDtos.TransferCreate;
import com.airline.service.common.CommerceSupport;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;

/** Ticket ownership, current flight facts and deterministic pickup timing; never trust browser-prefilled facts. */
/**
 * LỚP SERVICE / NGHIỆP VỤ: FlightTransferSupport.
 *
 * <p>Liên kết vé máy bay với yêu cầu xe, suy ra sân bay, chiều đón và thời gian phù hợp.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class FlightTransferSupport {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final CommerceSupport data;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public FlightTransferSupport(CommerceSupport data) {
    this.data = data;
  }

  private static final String SELECT = """
  SELECT b.id AS booking_id,b.order_id,b.user_id,b.passengers,b.status AS booking_status,
    f.id AS flight_id,f.code,f.origin,f.destination,f.departure,f.arrival,f.status AS flight_status,f.version AS flight_version,
    o.pnr,COALESCE(o.contact_name,u.display_name) AS contact_name,
    COALESCE(NULLIF(o.contact_phone,''),u.phone) AS contact_phone,
    (SELECT COUNT(*) FROM payments p WHERE p.booking_id=b.id AND p.status='SUCCEEDED') AS paid,
    (SELECT COUNT(*) FROM flight_impacts i WHERE i.booking_id=b.id AND i.status IN ('PENDING','REBOOK_REQUESTED')) AS unresolved
  FROM flight_bookings b JOIN flights f ON f.id=b.flight_id
    JOIN app_users u ON u.id=b.user_id LEFT JOIN booking_orders o ON o.id=b.order_id
  """;

  // Thực hiện thao tác tickets trong phạm vi liên kết vé máy bay với yêu cầu xe, suy ra sân bay, chiều đón và thời gian phù hợp.
  public List<Map<String, Object>> tickets(long user) {
    var rows = data.rows(
      SELECT +
        " WHERE b.user_id=? AND b.status='CONFIRMED' AND f.arrival>? AND EXISTS(SELECT 1 FROM payments p WHERE p.booking_id=b.id AND p.status='SUCCEEDED') ORDER BY f.departure,b.id",
      user,
      OffsetDateTime.now().minusDays(1)
    );
    for (var row : rows) {
      row.remove("userId");
      row.put("toAirportSupported", supported(row.get("origin").toString()));
      row.put(
        "fromAirportSupported",
        supported(row.get("destination").toString())
      );
    }
    return rows;
  }

  // Thực hiện thao tác ticket trong phạm vi liên kết vé máy bay với yêu cầu xe, suy ra sân bay, chiều đón và thời gian phù hợp.
  public Map<String, Object> ticket(long user, long id) {
    return data.one(SELECT + " WHERE b.id=? AND b.user_id=?", id, user);
  }

  // Thực hiện thao tác supported trong phạm vi liên kết vé máy bay với yêu cầu xe, suy ra sân bay, chiều đón và thời gian phù hợp.
  public static boolean supported(String airport) {
    return TransferRoutes.REGIONS.stream().anyMatch(r ->
      r.code().equals(airport)
    );
  }

  // Thực hiện thao tác airportAddress trong phạm vi liên kết vé máy bay với yêu cầu xe, suy ra sân bay, chiều đón và thời gian phù hợp.
  public static String airportAddress(String airport, boolean from) {
    var r = TransferRoutes.REGIONS.stream()
      .filter(x -> x.code().equals(airport))
      .findFirst()
      .orElseThrow(() ->
        error(BAD_REQUEST, "Sân bay này chưa có dịch vụ đưa đón.")
      );
    return (
      (from ? "Nhà ga đến, Sân bay " : "Nhà ga đi, Sân bay ") +
      r.airport() +
      " (" +
      airport +
      ")"
    );
  }

  // Thực hiện thao tác invalidReason trong phạm vi liên kết vé máy bay với yêu cầu xe, suy ra sân bay, chiều đón và thời gian phù hợp.
  public String invalidReason(Map<String, Object> t) {
    if (
      !"CONFIRMED".equals(t.get("bookingStatus")) || number(t, "paid") == 0
    ) return "Vé chưa thanh toán, đã hủy hoặc đã hoàn tiền. Hãy chọn vé đã xác nhận.";
    if (
      "CANCELLED".equals(t.get("flightStatus"))
    ) return "Chuyến bay đã bị hủy.";
    if (
      number(t, "unresolved") > 0
    ) return "Vé đang có thay đổi lịch bay cần bạn xác nhận trong Vé máy bay trước khi đặt xe.";
    return "";
  }

  // Thực hiện thao tác Plan trong phạm vi liên kết vé máy bay với yêu cầu xe, suy ra sân bay, chiều đón và thời gian phù hợp.
  public record Plan(
    TransferCreate request,
    Map<String, Object> snapshot,
    int travelMinutes
  ) {}

  // Thực hiện thao tác plan trong phạm vi liên kết vé máy bay với yêu cầu xe, suy ra sân bay, chiều đón và thời gian phù hợp.
  public Plan plan(
    Map<String, Object> t,
    FlightTransferRequest r,
    int rateVersion,
    String vehicle,
    boolean submit
  ) {
    String reason = invalidReason(t);
    if (!reason.isEmpty()) throw error(CONFLICT, reason);
    boolean from = "FROM_AIRPORT".equals(r.direction());
    if (
      !from && !Set.of("SCHEDULED", "DELAYED").contains(t.get("flightStatus"))
    ) throw error(
      CONFLICT,
      "Chuyến bay không còn phù hợp để đặt xe ra sân bay."
    );
    String airport = t.get(from ? "destination" : "origin").toString();
    var route = TransferRoutes.resolve(airport, airport, r.routeId());
    // Domestic service defaults: 30 km/h + 15 min road buffer; airport check-in 120 min; baggage 45 min.
    int travel = Math.max(
      20,
      (int) Math.ceil(route.distanceKm().doubleValue() * 2) + 15
    );
    var departure = OffsetDateTime.parse(t.get("departure").toString());
    var arrival = OffsetDateTime.parse(t.get("arrival").toString());
    var pickup = (
      from ? arrival.plusMinutes(45) : departure.minusMinutes(120 + travel)
    ).atZoneSameInstant(ZONE);
    if (
      pickup.toInstant().isBefore(Instant.now().plusSeconds(7200))
    ) throw error(
      BAD_REQUEST,
      "Giờ đón tính từ vé không còn đủ thời gian đặt trước 2 giờ. Hãy chọn chặng bay khác hoặc liên hệ hỗ trợ."
    );
    String address = Objects.toString(r.address(), "").strip();
    String name = Objects.toString(r.contactName(), "").isBlank()
      ? Objects.toString(t.get("contactName"), "")
      : r.contactName().strip();
    String phone = Objects.toString(r.contactPhone(), "").isBlank()
      ? Objects.toString(t.get("contactPhone"), "")
      : r.contactPhone().strip();
    if (
      submit &&
      (address.isBlank() ||
        name.isBlank() ||
        !phone.matches("[+0-9 ()-]{8,20}"))
    ) throw error(
      BAD_REQUEST,
      "Nhập địa chỉ chi tiết và bổ sung số điện thoại liên hệ hợp lệ."
    );
    var snapshot = new LinkedHashMap<String, Object>();
    for (String key : List.of(
      "bookingId",
      "orderId",
      "flightId",
      "code",
      "origin",
      "destination",
      "departure",
      "arrival",
      "passengers",
      "pnr"
    ))
      snapshot.put(key, t.get(key));
    snapshot.put("airport", airport);
    snapshot.put("pickupAt", pickup.toOffsetDateTime().toString());
    snapshot.put("travelMinutes", travel);
    snapshot.put("checkInMinutes", 120);
    snapshot.put("baggageMinutes", 45);
    snapshot.put("timingSource", "ROUTE_ESTIMATE_V1");
    var request = new TransferCreate(
      r.direction(),
      airport,
      airport,
      r.routeId(),
      pickup.toLocalDate().toString(),
      pickup.toLocalTime().withSecond(0).withNano(0).toString(),
      from ? airportAddress(airport, true) : address,
      from ? address : airportAddress(airport, false),
      t.get("code").toString(),
      ((Number) t.get("passengers")).intValue(),
      r.largeLuggage(),
      r.smallLuggage(),
      vehicle,
      name,
      phone,
      r.childSeat(),
      r.note(),
      rateVersion
    );
    return new Plan(request, snapshot, travel);
  }

  // Thực hiện thao tác changedReason trong phạm vi liên kết vé máy bay với yêu cầu xe, suy ra sân bay, chiều đón và thời gian phù hợp.
  public String changedReason(
    long user,
    long booking,
    Map<String, Object> snapshot
  ) {
    Map<String, Object> current;
    try {
      current = ticket(user, booking);
    } catch (org.springframework.web.server.ResponseStatusException e) {
      return "Vé liên kết không còn tồn tại.";
    }
    String invalid = invalidReason(current);
    if (!invalid.isEmpty()) return invalid;
    for (String k : List.of("flightId", "origin", "destination", "passengers"))
      if (
        !Objects.toString(current.get(k), "").equals(
          Objects.toString(snapshot.get(k), "")
        )
      ) return "Chặng bay hoặc số khách đã thay đổi. Cần cập nhật lại yêu cầu xe.";
    for (String k : List.of("departure", "arrival"))
      if (
        !OffsetDateTime.parse(current.get(k).toString())
          .toInstant()
          .equals(OffsetDateTime.parse(snapshot.get(k).toString()).toInstant())
      ) return "Lịch bay đã thay đổi. Cần cập nhật lại giờ đón; hệ thống không tự đổi lịch tài xế.";
    return "";
  }
}
