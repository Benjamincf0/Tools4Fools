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
import ca.mcgill.ecse321.hardwarestoremanagement.model.Manager;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;

@ExtendWith(MockitoExtension.class)
public class CustomerServiceTests {

  private static final String USERNAME = "test-customer";

  @Mock
  private AccountRepository accountRepository;

  @InjectMocks
  private CustomerService service;

  @Test
  public void testFindCustomer() {
    Customer customer = new Customer();
    Account account = new Account(USERNAME, "hash", "customer@test.com");
    account.addRole(new Manager());
    account.addRole(customer);
    when(accountRepository.findAccountByUsername(USERNAME)).thenReturn(account);

    assertSame(customer, service.findCustomer(USERNAME));
  }

  @Test
  public void testFindCustomerWithoutCustomerRole() {
    Account account = new Account(USERNAME, "hash", "manager@test.com");
    account.addRole(new Manager());
    when(accountRepository.findAccountByUsername(USERNAME)).thenReturn(account);

    assertForbidden();
  }

  @Test
  public void testFindCustomerAccountNotFound() {
    assertForbidden();
  }

  private void assertForbidden() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.findCustomer(USERNAME));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    assertEquals(List.of("Only customers can perform this action"), e.getErrors());
  }
}
