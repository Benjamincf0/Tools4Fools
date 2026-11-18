package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.sql.Date;
import java.util.List;

public final class RentalDtos {
  private RentalDtos() {}

  public record QuoteRequest(
      @NotNull Integer toolTypeId,
      @NotNull @Positive Integer quantity,
      @NotNull Date startDate,
      @NotNull Date endDate) {}

  public record CreateRequest(
      @NotNull Integer toolTypeId,
      @NotNull @Positive Integer quantity,
      @NotNull Date startDate,
      @NotNull Date endDate,
      @NotBlank String paymentToken) {
    @Override
    public String toString() {
      return "CreateRequest[payment token redacted]";
    }
  }

  public record QuoteResponse(
      int toolTypeId,
      int quantity,
      Date startDate,
      Date endDate,
      long days,
      double dailyRate,
      double originalPrice,
      double amount,
      List<Integer> discountIds) {}

  public record Created(
      int rentalId,
      int paymentId,
      List<Integer> toolIds,
      Date startDate,
      Date endDate,
      double originalPrice,
      double amount) {}
}
