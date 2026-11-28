package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import ca.mcgill.ecse321.hardwarestoremanagement.config.AccountSessionIdentity;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.AccountDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/accounts")
public class AccountController {
  private final AccountService accounts;

  public AccountController(AccountService accounts) {
    this.accounts = accounts;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public AccountDtos.Response signup(@Valid @RequestBody AccountDtos.Create request) {
    return new AccountDtos.Response(accounts.createCustomer(request));
  }

  @PostMapping("/employees")
  @ResponseStatus(HttpStatus.CREATED)
  public AccountDtos.Response employee(
      Authentication principal, @Valid @RequestBody AccountDtos.Create request) {
    return new AccountDtos.Response(
        accounts.createEmployee((AccountSessionIdentity) principal.getDetails(), request));
  }

  @GetMapping("/employees")
  public java.util.List<AccountDtos.EmployeeSummary> employees(Authentication principal) {
    return accounts.listEmployees((AccountSessionIdentity) principal.getDetails()).stream()
        .map(AccountDtos.EmployeeSummary::new)
        .toList();
  }

  @GetMapping("/me")
  public AccountDtos.Response me(Authentication principal) {
    return new AccountDtos.Response(
        accounts.current((AccountSessionIdentity) principal.getDetails()));
  }

  @PatchMapping("/me")
  public AccountDtos.Response profile(
      Authentication principal,
      @Valid @RequestBody AccountDtos.Profile body,
      HttpServletRequest request) {
    var result =
        new AccountDtos.Response(
            accounts.updateProfile((AccountSessionIdentity) principal.getDetails(), body));
    if (!principal.getName().equals(result.username())) request.getSession().invalidate();
    return result;
  }

  @PatchMapping("/me/password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void password(
      Authentication principal,
      @Valid @RequestBody AccountDtos.Password body,
      HttpServletRequest request) {
    accounts.updatePassword((AccountSessionIdentity) principal.getDetails(), body);
    request.getSession().invalidate();
  }
}
