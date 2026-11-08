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
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Manager;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;

@ExtendWith(MockitoExtension.class)
public class ManagerServiceTests {

  private static final String USERNAME = "test-manager";

  @Mock
  private AccountRepository accountRepository;

  @InjectMocks
  private ManagerService service;

  @Test
  public void testFindManager() {
    Manager manager = new Manager();
    Account account = new Account(USERNAME, "hash", "manager@test.com");
    account.addRole(new Employee());
    account.addRole(manager);
    when(accountRepository.findAccountByUsername(USERNAME)).thenReturn(account);

    assertSame(manager, service.findManager(USERNAME));
  }

  @Test
  public void testFindManagerAccountWithoutManagerRole() {
    Account account = new Account(USERNAME, "hash", "employee@test.com");
    account.addRole(new Employee());
    when(accountRepository.findAccountByUsername(USERNAME)).thenReturn(account);

    assertForbidden();
  }

  @Test
  public void testFindManagerAccountNotFound() {
    assertForbidden();
  }

  private void assertForbidden() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.findManager(USERNAME));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    assertEquals(List.of("Only managers can perform this action"), e.getErrors());
  }
}
