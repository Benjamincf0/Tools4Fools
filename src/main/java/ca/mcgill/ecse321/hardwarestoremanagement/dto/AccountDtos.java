package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import ca.mcgill.ecse321.hardwarestoremanagement.model.*;
import jakarta.validation.constraints.*;
import java.util.List;

/** Passwords are accepted only in requests and never included in responses. */
public final class AccountDtos {
  private AccountDtos() {}

  public record Create(
      @NotBlank String username,
      @NotBlank @Size(min = 8, max = 72) String password,
      @NotBlank @Email @Size(max = 255) String email) {
    @Override
    public String toString() {
      return "Create[credentials redacted]";
    }
  }

  public record Profile(
      @NotBlank String username,
      @NotBlank @Email @Size(max = 255) String email,
      String currentPassword) {
    @Override
    public String toString() {
      return "Profile[credentials redacted]";
    }
  }

  /** id is the Employee role's id, which workshops use as teacherId. */
  public record EmployeeSummary(int id, String username) {
    public EmployeeSummary(Account account) {
      this(
          account.getRole().stream().filter(Employee.class::isInstance).findFirst().get().getId(),
          account.getUsername());
    }
  }

  public record Password(
      @NotBlank String currentPassword, @NotBlank @Size(min = 8, max = 72) String newPassword) {
    @Override
    public String toString() {
      return "Password[credentials redacted]";
    }
  }

  public record Response(int id, String username, String email, List<String> roles) {
    public Response(Account account) {
      this(
          account.getId(),
          account.getUsername(),
          account.getEmail(),
          account.getRole().stream()
              .map(role ->
                  role instanceof Manager
                      ? "Manager"
                      : role instanceof Employee ? "Employee" : "Customer")
              .toList());
    }
  }
}
