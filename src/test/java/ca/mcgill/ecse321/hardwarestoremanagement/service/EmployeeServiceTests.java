package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;

@ExtendWith(MockitoExtension.class)
public class EmployeeServiceTests {

  private static final String USERNAME = "test-employee";

  @Mock
  private AccountRepository accountRepository;

  @InjectMocks
  private EmployeeService service;

  @Test
  public void testFindEmployee() {
    Employee employee = new Employee();
    Account account = new Account(USERNAME, "hash", "employee@test.com");
    account.addRole(new Customer());
    account.addRole(employee);
    when(accountRepository.findAccountByUsername(USERNAME)).thenReturn(account);

    assertSame(employee, service.findEmployee(USERNAME));
  }

  @Test
  public void testFindEmployeeAccountWithoutEmployeeRole() {
    Account account = new Account(USERNAME, "hash", "customer@test.com");
    account.addRole(new Customer());
    when(accountRepository.findAccountByUsername(USERNAME)).thenReturn(account);

    assertForbidden();
  }

  @Test
  public void testFindEmployeeAccountNotFound() {
    assertForbidden();
  }

  private void assertForbidden() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.findEmployee(USERNAME));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    assertEquals(List.of("Only employees can perform this action"), e.getErrors());
  }
}
