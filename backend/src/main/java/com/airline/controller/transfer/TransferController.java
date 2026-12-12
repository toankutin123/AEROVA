package com.airline.controller.transfer;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.dto.transfer.TransferDtos;
import com.airline.service.transfer.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: TransferController.
 *
 * <p>Cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class TransferController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final TransferService transfers;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public TransferController(TransferService transfers) {
    this.transfers = transfers;
  }

  @GetMapping("/transfers/flight-tickets")
  // Thực hiện thao tác flightTickets trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object flightTickets(@AuthenticationPrincipal SessionUser user) {
    return transfers.flightTickets(user.id());
  }

  @PostMapping("/transfers/from-flight/preview")
  // Thực hiện thao tác previewFlight trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object previewFlight(
    @AuthenticationPrincipal SessionUser user,
    @Valid @RequestBody TransferDtos.FlightTransferRequest request
  ) {
    return transfers.previewFromFlight(user.id(), request);
  }

  @PostMapping("/transfers/from-flight")
  @ResponseStatus(HttpStatus.CREATED)
  // Thực hiện thao tác createFromFlight trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object createFromFlight(
    @AuthenticationPrincipal SessionUser user,
    @Valid @RequestBody TransferDtos.FlightTransferRequest request
  ) {
    return transfers.saveFromFlight(user.id(), null, null, request);
  }

  @PutMapping("/transfers/{id}/from-flight")
  // Thực hiện thao tác editFromFlight trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object editFromFlight(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id,
    @RequestParam int version,
    @Valid @RequestBody TransferDtos.FlightTransferRequest request
  ) {
    return transfers.saveFromFlight(user.id(), id, version, request);
  }

  @GetMapping("/transfers")
  // Thực hiện thao tác myTransfers trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object myTransfers(@AuthenticationPrincipal SessionUser user) {
    return transfers.customerTrips(user.id());
  }

  @PostMapping("/transfers")
  @ResponseStatus(HttpStatus.CREATED)
  // Thực hiện thao tác createTransfer trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object createTransfer(
    @AuthenticationPrincipal SessionUser user,
    @Valid @RequestBody com.airline.dto.transfer.TransferDtos.TransferCreate r
  ) {
    return transfers.create(user.id(), r);
  }

  @PutMapping("/transfers/{id}/cancel")
  // Thực hiện thao tác cancelTransfer trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object cancelTransfer(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id,
    @Valid @RequestBody com.airline.dto.transfer.TransferDtos.CancelRequest r
  ) {
    return transfers.cancelCustomer(user.id(), id, r);
  }

  @GetMapping("/admin/transfers")
  // Thực hiện thao tác adminTransfers trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object adminTransfers() {
    return transfers.adminTrips();
  }

  @GetMapping("/transfers/rates")
  // Thực hiện thao tác transferRates trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object transferRates() {
    return transfers.rates();
  }

  @PutMapping("/admin/transfers/rates")
  // Thực hiện thao tác updateTransferRates trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object updateTransferRates(
    @Valid @RequestBody com.airline.dto.transfer.TransferDtos.RatesRequest r
  ) {
    return transfers.updateRates(r);
  }

  @GetMapping("/transfers/{id}")
  // Thực hiện thao tác myTransfer trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object myTransfer(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id
  ) {
    return transfers.customerTrip(user.id(), id);
  }

  @PutMapping("/transfers/{id}")
  // Thực hiện thao tác editTransfer trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object editTransfer(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id,
    @RequestParam int version,
    @Valid @RequestBody com.airline.dto.transfer.TransferDtos.TransferCreate r
  ) {
    return transfers.edit(user.id(), id, version, r);
  }

  @PutMapping("/admin/transfers/{id}/resolve")
  // Thực hiện thao tác resolveTransfer trong phạm vi cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến.
  public Object resolveTransfer(
    @PathVariable long id,
    @Valid @RequestBody com.airline.dto.transfer.TransferDtos.ResolveRequest r
  ) {
    return transfers.resolve(id, r);
  }
}
