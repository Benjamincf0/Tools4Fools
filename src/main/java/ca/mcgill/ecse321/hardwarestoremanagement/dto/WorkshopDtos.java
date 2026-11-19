package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import ca.mcgill.ecse321.hardwarestoremanagement.model.*;
import jakarta.validation.constraints.NotBlank;
import java.sql.Date;
import java.sql.Time;

public final class WorkshopDtos {
  private WorkshopDtos() {}

  public record Register(@NotBlank String paymentToken) {
    @Override
    public String toString() {
      return "Register[payment token redacted]";
    }
  }

  public record Response(
      int id,
      Date startDate,
      Date endDate,
      Time startTime,
      Time endTime,
      int teacherId,
      Integer toolTypeId,
      double price,
      int capacity,
      long availableSeats,
      boolean cancelled) {
    public Response(Workshop w, long seatsTaken) {
      this(
          w.getId(),
          w.getStartDate(),
          w.getEndDate(),
          w.getStartTime(),
          w.getEndTime(),
          w.getTeacher().getId(),
          w.getTeaches() == null ? null : w.getTeaches().getId(),
          w.getPrice(),
          w.getCapacity(),
          Math.max(0, w.getCapacity() - seatsTaken),
          w.getCancelled());
    }
  }

  public record Registration(
      int id, int workshopId, int paymentId, double amount, double originalPrice) {
    public Registration(WorkshopRegistration r) {
      this(
          r.getId(),
          r.getWorkshop().getId(),
          r.getPayment().getId(),
          r.getPayment().getAmount(),
          r.getWorkshop().getPrice());
    }
  }

  public record Completion(int registrationId, int workshopId, int customerId, Date completedAt) {
    public Completion(WorkshopRegistration registration, Certificate certificate) {
      this(
          registration.getId(),
          registration.getWorkshop().getId(),
          registration.getCustomer().getId(),
          certificate.getDateIssued());
    }
  }
}
