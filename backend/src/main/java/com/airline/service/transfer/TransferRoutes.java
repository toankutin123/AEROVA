package com.airline.service.transfer;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Demo road distances owned by the server, not live map measurements. */
/**
 * LỚP SERVICE / NGHIỆP VỤ: TransferRoutes.
 *
 * <p>Danh mục tuyến/khu vực sân bay và công thức tính khoảng cách, loại xe, giá theo km.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class TransferRoutes {

  private TransferRoutes() {}

  // Thực hiện thao tác Route trong phạm vi danh mục tuyến/khu vực sân bay và công thức tính khoảng cách, loại xe, giá theo km.
  public record Route(String id, String name, BigDecimal distanceKm) {}

  // Thực hiện thao tác Region trong phạm vi danh mục tuyến/khu vực sân bay và công thức tính khoảng cách, loại xe, giá theo km.
  public record Region(
    String code,
    String name,
    String airport,
    List<Route> routes
  ) {}

  private static Route route(String id, String name, String km) {
    return new Route(id, name, new BigDecimal(km));
  }

  public static final List<Region> REGIONS = List.of(
    new Region(
      "HAN",
      "Hà Nội",
      "Nội Bài",
      List.of(
        route("HAN_CAU_GIAY", "Cầu Giấy", "28.5"),
        route("HAN_HOAN_KIEM", "Hoàn Kiếm", "30"),
        route("HAN_TAY_HO", "Tây Hồ", "22"),
        route("HAN_HA_DONG", "Hà Đông", "38"),
        route("HAN_LONG_BIEN", "Long Biên", "27")
      )
    ),
    new Region(
      "SGN",
      "TP. Hồ Chí Minh",
      "Tân Sơn Nhất",
      List.of(
        route("SGN_QUAN_1", "Khu vực Quận 1", "8"),
        route("SGN_QUAN_7", "Khu vực Quận 7", "18"),
        route("SGN_THU_DUC", "Khu vực Thủ Đức", "20"),
        route("SGN_BINH_THANH", "Khu vực Bình Thạnh", "9.5")
      )
    ),
    new Region(
      "DAD",
      "Đà Nẵng",
      "Đà Nẵng",
      List.of(
        route("DAD_HAI_CHAU", "Hải Châu", "5"),
        route("DAD_SON_TRA", "Sơn Trà", "9"),
        route("DAD_NGU_HANH_SON", "Ngũ Hành Sơn", "12"),
        route("DAD_LIEN_CHIEU", "Liên Chiểu", "13")
      )
    ),
    new Region(
      "PQC",
      "Phú Quốc",
      "Phú Quốc",
      List.of(
        route("PQC_DUONG_DONG", "Dương Đông", "12"),
        route("PQC_AN_THOI", "An Thới", "18"),
        route("PQC_GANH_DAU", "Gành Dầu", "32")
      )
    ),
    new Region(
      "DLI",
      "Đà Lạt – Liên Khương",
      "Liên Khương",
      List.of(
        route("DLI_TRUNG_TAM", "Trung tâm Đà Lạt", "30"),
        route("DLI_TUYEN_LAM", "Hồ Tuyền Lâm", "26"),
        route("DLI_TRAI_MAT", "Trại Mát", "38")
      )
    )
  );

  // Thực hiện thao tác resolve trong phạm vi danh mục tuyến/khu vực sân bay và công thức tính khoảng cách, loại xe, giá theo km.
  public static Route resolve(String region, String airport, String routeId) {
    if (
      region == null || !region.equals(airport)
    ) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Khu vực đón phải thuộc vùng phục vụ của sân bay đã chọn."
    );
    return REGIONS.stream()
      .filter(r -> r.code().equals(region))
      .flatMap(r -> r.routes().stream())
      .filter(r -> r.id().equals(routeId))
      .findFirst()
      .orElseThrow(() ->
        new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Vui lòng chọn tuyến trong khu vực phục vụ. Tuyến khác vùng không được chấp nhận."
        )
      );
  }
}
