package ca.mcgill.ecse321.hardwarestoremanagement.service;

import ca.mcgill.ecse321.hardwarestoremanagement.config.AccountSessionIdentity;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.AccountDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.*;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.*;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
  private final AccountRepository accounts;
  private final CustomerRepository customers;
  private final EmployeeRepository employees;
  private final PasswordEncoder encoder;

  public AccountService(
      AccountRepository accounts,
      CustomerRepository customers,
      EmployeeRepository employees,
      PasswordEncoder encoder) {
    this.accounts = accounts;
    this.customers = customers;
    this.employees = employees;
    this.encoder = encoder;
  }

  /** Public registration always grants only the Customer role. */
  @Transactional
  public Account createCustomer(AccountDtos.Create request) {
    return create(request, false);
  }

  /** Only an existing manager can create an employee. Employees may also use customer services. */
  @Transactional
  public Account createEmployee(AccountSessionIdentity actor, AccountDtos.Create request) {
    if (current(actor).getRole().stream().noneMatch(Manager.class::isInstance))
      throw error(HttpStatus.FORBIDDEN, "Only managers can create employee accounts");
    return create(request, true);
  }

  /** Only a manager can list employees, e.g. to pick a workshop instructor. */
  @Transactional(readOnly = true)
  public java.util.List<Account> listEmployees(AccountSessionIdentity actor) {
    if (current(actor).getRole().stream().noneMatch(Manager.class::isInstance))
      throw error(HttpStatus.FORBIDDEN, "Only managers can view employees");
    return accounts.findEmployeeAccounts();
  }

  private Account create(AccountDtos.Create request, boolean employee) {
    validateProfile(request.username(), request.email());
    validatePassword(request.password());
    uniqueUsername(request.username(), null);
    Account account =
        new Account(request.username(), encoder.encode(request.password()), request.email());
    account.addRole(customers.save(new Customer()));
    if (employee) account.addRole(employees.save(new Employee()));
    return accounts.save(account);
  }

  @Transactional(readOnly = true)
  public Account current(AccountSessionIdentity identity) {
    return requireIdentity(accounts.findAccountById(identity.accountId()), identity);
  }

  @Transactional
  public Account updateProfile(AccountSessionIdentity actor, AccountDtos.Profile request) {
    Account account = lockedCurrent(actor);
    validateProfile(request.username(), request.email());
    if (!account.getUsername().equals(request.username())) {
      verifyPassword(account, request.currentPassword());
      uniqueUsername(request.username(), account);
      account.invalidateSessions();
    }
    account.setUsername(request.username());
    account.setEmail(request.email());
    return accounts.save(account);
  }

  @Transactional
  public void updatePassword(AccountSessionIdentity actor, AccountDtos.Password request) {
    Account account = lockedCurrent(actor);
    verifyPassword(account, request.currentPassword());
    validatePassword(request.newPassword());
    account.setPasswordHash(encoder.encode(request.newPassword()));
    account.invalidateSessions();
    accounts.save(account);
  }

  private Account lockedCurrent(AccountSessionIdentity identity) {
    return requireIdentity(accounts.findForWorkshopRegistration(identity.accountId()), identity);
  }

  private Account requireIdentity(Account account, AccountSessionIdentity identity) {
    if (account == null || account.getAuthenticationVersion() != identity.authenticationVersion())
      throw error(HttpStatus.UNAUTHORIZED, "Account credentials changed; please log in again");
    return account;
  }

  private void uniqueUsername(String username, Account self) {
    Account existing = accounts.findAccountByUsername(username);
    if (existing != null && (self == null || existing.getId() != self.getId()))
      throw error(HttpStatus.CONFLICT, "Username already exists");
  }

  private void verifyPassword(Account account, String password) {
    if (password == null || !encoder.matches(password, account.getPasswordHash()))
      throw error(HttpStatus.FORBIDDEN, "Current password is incorrect");
  }

  private void validateProfile(String username, String email) {
    if (username == null
        || username.isBlank()
        || !username.equals(username.trim())
        || username.length() > 100)
      throw error(
          HttpStatus.BAD_REQUEST,
          "Username must contain 1 to 100 characters without surrounding spaces");
    if (email == null || email.length() > 255 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
      throw error(HttpStatus.BAD_REQUEST, "Valid email is required");
  }

  private void validatePassword(String password) {
    if (password == null
        || password.isBlank()
        || password.length() < 8
        || password.getBytes(StandardCharsets.UTF_8).length > 72)
      throw error(
          HttpStatus.BAD_REQUEST,
          "Password must have at least 8 characters and at most 72 UTF-8 bytes");
  }

  private static HardwareStoreException error(HttpStatus status, String message) {
    return new HardwareStoreException(status, message);
  }
}
