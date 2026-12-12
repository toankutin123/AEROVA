package com.airline.dto.flight;
import jakarta.validation.constraints.*;
import java.time.*;
public final class FlightDiscoveryDtos {
 private FlightDiscoveryDtos() {}
 // Giờ tìm kiếm luôn là giờ địa phương Việt Nam; khoảng giờ đóng cả hai đầu.
 public record Watch(@NotNull @Pattern(regexp="[A-Z]{3}") String origin,
                     @NotNull @Pattern(regexp="[A-Z]{3}") String destination,
                     @NotNull LocalDate date,
                     @NotNull LocalTime fromTime,@NotNull LocalTime toTime,@Min(0) Long maxPrice) {}
 public record FlightReview(@Min(1) @Max(5) int rating,
                            @Min(1) @Max(5) int comfortRating,
                            @NotNull @Size(max=1000) String comment,
                            boolean publicComment) {}
}
