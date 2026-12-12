package com.airline.dto.transfer;

import jakarta.validation.constraints.*;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: TransferDtos.
 *
 * <p>Nhóm DTO cho hồ sơ tài xế, yêu cầu xe, tuyến đón, khoảng cách và trạng thái chuyến.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class TransferDtos {

  private TransferDtos() {}

  // Thực hiện thao tác DriverApplication trong phạm vi nhóm DTO cho hồ sơ tài xế, yêu cầu xe, tuyến đón, khoảng cách và trạng thái chuyến.
  public record DriverApplication(
    @NotBlank @Size(min = 2, max = 80) String fullName,
    @NotBlank @Pattern(regexp = "[+0-9 ()-]{8,20}") String phone,
    @NotBlank @Size(max = 250) String address,
    @NotBlank String dateOfBirth,
    @NotBlank @Pattern(regexp = "[0-9]{9,12}") String citizenId,
    @NotBlank @Size(max = 30) String licenseNumber,
    @NotBlank @Pattern(regexp = "[A-Za-z0-9]{1,8}") String licenseClass,
    @NotBlank String licenseExpiry,
    @NotBlank @Pattern(regexp = "[0-9A-Z.-]{6,15}") String plateNumber,
    @NotBlank @Size(max = 50) String vehicleBrand,
    @NotBlank @Size(max = 60) String vehicleModel,
    @NotBlank @Size(max = 30) String vehicleColor,
    @NotBlank @Pattern(regexp = "SEDAN|SUV|MPV|VAN") String vehicleType,
    @Min(1) @Max(15) int passengerCapacity,
    @NotBlank @Pattern(regexp = "HAN|SGN|DAD|PQC|DLI") String serviceArea,
    @Min(0) @Max(20) int luggageCapacity,
    boolean hasChildSeat,
    @NotNull @Min(0) Integer version,
    @NotBlank String profilePhoto,
    @NotBlank String citizenFront,
    @NotBlank String citizenBack,
    @NotBlank String licensePhoto,
    @NotBlank String registrationPhoto,
    @NotBlank String vehiclePhoto
  ) {}

  // Thực hiện thao tác ReviewRequest trong phạm vi nhóm DTO cho hồ sơ tài xế, yêu cầu xe, tuyến đón, khoảng cách và trạng thái chuyến.
  public record ReviewRequest(
    @NotBlank
    @Pattern(regexp = "APPROVED|NEEDS_INFO|REJECTED|SUSPENDED")
    String status,
    @Size(max = 500) String reason,
    @NotNull @Min(0) Integer version,
    boolean phoneConfirmed
  ) {}

  // Thực hiện thao tác ReadyRequest trong phạm vi nhóm DTO cho hồ sơ tài xế, yêu cầu xe, tuyến đón, khoảng cách và trạng thái chuyến.
  public record ReadyRequest(@NotNull Boolean ready) {}

  // Thực hiện thao tác TransferCreate trong phạm vi nhóm DTO cho hồ sơ tài xế, yêu cầu xe, tuyến đón, khoảng cách và trạng thái chuyến.
  public record TransferCreate(
    @NotBlank @Pattern(regexp = "TO_AIRPORT|FROM_AIRPORT") String direction,
    @NotBlank @Pattern(regexp = "HAN|SGN|DAD|PQC|DLI") String airport,
    @NotBlank @Pattern(regexp = "HAN|SGN|DAD|PQC|DLI") String pickupRegion,
    @NotBlank @Size(max = 60) String routeId,
    @NotBlank String pickupDate,
    @NotBlank String pickupTime,
    @NotBlank @Size(max = 300) String pickupAddress,
    @NotBlank @Size(max = 300) String dropoffAddress,
    @Size(max = 20) String flightCode,
    @Min(1) @Max(14) int passengers,
    @Min(0) @Max(20) int largeLuggage,
    @Min(0) @Max(20) int smallLuggage,
    @NotBlank @Pattern(regexp = "SEDAN|SUV|MPV|VAN") String vehicleType,
    @NotBlank @Size(max = 80) String contactName,
    @NotBlank @Pattern(regexp = "[+0-9 ()-]{8,20}") String contactPhone,
    boolean childSeat,
    @Size(max = 500) String note,
    @NotNull @Min(0) Integer rateVersion
  ) {}

  // Thực hiện thao tác FlightTransferRequest trong phạm vi nhóm DTO cho hồ sơ tài xế, yêu cầu xe, tuyến đón, khoảng cách và trạng thái chuyến.
  public record FlightTransferRequest(
    @NotNull @Positive Long bookingId,
    @NotBlank @Pattern(regexp = "TO_AIRPORT|FROM_AIRPORT") String direction,
    @NotBlank @Size(max = 60) String routeId,
    @Size(max = 300) String address,
    @Min(0) @Max(20) int largeLuggage,
    @Min(0) @Max(20) int smallLuggage,
    @Pattern(regexp = "SEDAN|SUV|MPV|VAN") String vehicleType,
    @Size(max = 80) String contactName,
    @Size(max = 20) String contactPhone,
    boolean childSeat,
    @Size(max = 500) String note,
    @Min(0) Integer rateVersion,
    @Min(0) Long flightVersion,
    @Positive Long flightId
  ) {}

  // Thực hiện thao tác StatusRequest trong phạm vi nhóm DTO cho hồ sơ tài xế, yêu cầu xe, tuyến đón, khoảng cách và trạng thái chuyến.
  public record StatusRequest(
    @NotBlank
    @Pattern(regexp = "EN_ROUTE|ARRIVED|IN_PROGRESS|COMPLETED|CANCELLED")
    String status,
    @Size(max = 500) String reason
  ) {}

  // Thực hiện thao tác CancelRequest trong phạm vi nhóm DTO cho hồ sơ tài xế, yêu cầu xe, tuyến đón, khoảng cách và trạng thái chuyến.
  public record CancelRequest(
    @NotBlank @Size(min = 5, max = 500) String reason
  ) {}

  // Thực hiện thao tác ResolveRequest trong phạm vi nhóm DTO cho hồ sơ tài xế, yêu cầu xe, tuyến đón, khoảng cách và trạng thái chuyến.
  public record ResolveRequest(
    @NotBlank @Pattern(regexp = "REOPEN|CANCEL") String action,
    @NotBlank @Size(min = 5, max = 500) String reason,
    @NotNull @Min(0) Integer version
  ) {}

  // Thực hiện thao tác RatesRequest trong phạm vi nhóm DTO cho hồ sơ tài xế, yêu cầu xe, tuyến đón, khoảng cách và trạng thái chuyến.
  public record RatesRequest(
    @NotNull @Min(1) @Max(1000000) Long sedanPerKm,
    @NotNull @Min(1) @Max(1000000) Long suvPerKm,
    @NotNull @Min(1) @Max(1000000) Long mpvPerKm,
    @NotNull @Min(1) @Max(1000000) Long vanPerKm,
    @Min(0) @Max(100000000) long sedan,
    @Min(0) @Max(100000000) long suv,
    @Min(0) @Max(100000000) long mpv,
    @Min(0) @Max(100000000) long van,
    @Min(0) @Max(100000000) long han,
    @Min(0) @Max(100000000) long sgn,
    @Min(0) @Max(100000000) long dad,
    @Min(0) @Max(100000000) long pqc,
    @Min(0) @Max(100000000) long dli,
    @Min(0) @Max(100000000) long childSeat,
    @Min(0) @Max(100000000) long extraLuggage,
    @NotNull @Min(0) Integer version
  ) {}
}
