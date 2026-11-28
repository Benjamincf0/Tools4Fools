package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.AccountDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.*;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AccountServiceTests {
  final ca.mcgill.ecse321.hardwarestoremanagement.config.AccountSessionIdentity actor =
      new ca.mcgill.ecse321.hardwarestoremanagement.config.AccountSessionIdentity(1, 0);
  AccountRepository accounts;
  CustomerRepository customers;
  EmployeeRepository employees;
  BCryptPasswordEncoder encoder;
  AccountService service;

  @BeforeEach
  void setup() {
    accounts = mock(AccountRepository.class);
    customers = mock(CustomerRepository.class);
    employees = mock(EmployeeRepository.class);
    encoder = new BCryptPasswordEncoder(4);
    service = new AccountService(accounts, customers, employees, encoder);
    when(customers.save(any())).thenAnswer(i -> i.getArgument(0));
    when(employees.save(any())).thenAnswer(i -> i.getArgument(0));
    when(accounts.save(any())).thenAnswer(i -> i.getArgument(0));
  }

  Account account() {
    Account a = new Account("alice", encoder.encode("old-password"), "alice@example.com");
    a.setId(1);
    a.addRole(new Customer());
    when(accounts.findAccountByUsername("alice")).thenReturn(a);
    when(accounts.findAccountById(1)).thenReturn(a);
    when(accounts.findForWorkshopRegistration(1)).thenReturn(a);
    return a;
  }

  @Test
  void signupUsesSaltedHashAndOnlyCustomerRole() {
    var req = new AccountDtos.Create("alice", "secret-pass", "alice@example.com");
    Account a = service.createCustomer(req), b = service.createCustomer(req);
    assertTrue(encoder.matches(req.password(), a.getPasswordHash()));
    assertNotEquals(req.password(), a.getPasswordHash());
    assertNotEquals(a.getPasswordHash(), b.getPasswordHash());
    assertTrue(a.getRole(0) instanceof Customer);
    assertEquals(1, a.numberOfRole());
    assertFalse(a.toString().contains(a.getPasswordHash()));
    assertFalse(req.toString().contains(req.password()));
    assertFalse(new AccountDtos.Password("old-secret", "new-secret").toString().contains("secret"));
  }

  @Test
  void duplicateUsernameIsRejected() {
    account();
    assertEquals(
        409,
        assertThrows(
                HardwareStoreException.class,
                () ->
                    service.createCustomer(
                        new AccountDtos.Create("alice", "secret-pass", "a@example.com")))
            .getStatus()
            .value());
    verify(accounts, never()).save(any());
  }

  @Test
  void customersCannotCreateEmployees() {
    account();
    assertEquals(
        403,
        assertThrows(
                HardwareStoreException.class,
                () ->
                    service.createEmployee(
                        actor, new AccountDtos.Create("bob", "secret-pass", "b@example.com")))
            .getStatus()
            .value());
  }

  @Test
  void managersCreateEmployeesWithCustomerRole() {
    Account manager = account();
    manager.setRole(new Manager());
    Account employee =
        service.createEmployee(
            actor, new AccountDtos.Create("bob", "secret-pass", "b@example.com"));
    assertEquals(2, employee.numberOfRole());
    assertTrue(employee.getRole().stream().anyMatch(Employee.class::isInstance));
  }

  @Test
  void managersListEmployees() {
    account().setRole(new Manager());
    Account employee = new Account("bob", "hash", "b@example.com");
    when(accounts.findEmployeeAccounts()).thenReturn(java.util.List.of(employee));
    assertEquals(java.util.List.of(employee), service.listEmployees(actor));
  }

  @Test
  void customersCannotListEmployees() {
    account();
    assertEquals(
        403,
        assertThrows(HardwareStoreException.class, () -> service.listEmployees(actor))
            .getStatus()
            .value());
    verify(accounts, never()).findEmployeeAccounts();
  }

  @Test
  void passwordChangeRequiresOldPasswordAndStoresNewHash() {
    Account a = account();
    assertThrows(
        HardwareStoreException.class,
        () -> service.updatePassword(actor, new AccountDtos.Password("wrong", "new-password")));
    service.updatePassword(actor, new AccountDtos.Password("old-password", "new-password"));
    assertTrue(encoder.matches("new-password", a.getPasswordHash()));
    assertFalse(encoder.matches("old-password", a.getPasswordHash()));
  }

  @Test
  void renamingRequiresPasswordAndChecksUniqueness() {
    Account a = account();
    assertThrows(
        HardwareStoreException.class,
        () -> service.updateProfile(actor, new AccountDtos.Profile("bob", "b@example.com", null)));
    service.updateProfile(actor, new AccountDtos.Profile("bob", "b@example.com", "old-password"));
    assertEquals("bob", a.getUsername());
  }

  @Test
  void oversizedUtf8PasswordIsRejected() {
    assertThrows(
        HardwareStoreException.class,
        () ->
            service.createCustomer(
                new AccountDtos.Create("alice", "é".repeat(37), "a@example.com")));
  }

  @Test
  void oversizedEmailIsRejectedBeforeDatabaseWrite() {
    String email =
        "a".repeat(64)
            + "@"
            + "b".repeat(63)
            + "."
            + "c".repeat(63)
            + "."
            + "d".repeat(63)
            + ".com";
    assertEquals(
        400,
        assertThrows(
                HardwareStoreException.class,
                () -> service.createCustomer(new AccountDtos.Create("alice", "secret-pass", email)))
            .getStatus()
            .value());
    verify(accounts, never()).save(any());
    verify(customers, never()).save(any());
  }
}
