package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;

// Business methods tests

@ExtendWith(MockitoExtension.class)
public class LoginServiceTests {
  @Mock
  private AccountRepository accountRepository;

  @Mock
  private PasswordEncoder passwordEncoder;

  @InjectMocks
  private LoginService loginService;

  @Test
  public void testLoginWithCorrectPassword() {
    Account account = new Account("dominic", "storedHash", "dominic@example.com");
    when(accountRepository.findAccountByUsername("dominic")).thenReturn(account);
    when(passwordEncoder.matches("correctPassword", "storedHash")).thenReturn(true);

    Account result = loginService.authenticate("dominic", "correctPassword");

    assertSame(account, result);
    verify(passwordEncoder).matches("correctPassword", "storedHash");
  }

  @Test
  public void testLoginWithWrongPassword() {
    Account account = new Account("dominic", "storedHash", "dominic@example.com");
    when(accountRepository.findAccountByUsername("dominic")).thenReturn(account);
    when(passwordEncoder.matches("wrongPassword", "storedHash")).thenReturn(false);

    HardwareStoreException error = assertThrows(HardwareStoreException.class, () -> loginService.authenticate("dominic", "wrongPassword"));

    assertEquals(HttpStatus.UNAUTHORIZED, error.getStatus());
    assertEquals("Invalid username or password.", error.getMessage());
  }

  @Test
  public void testLoginWithUnknownUsername() {
    when(accountRepository.findAccountByUsername("unknown")).thenReturn(null);

    HardwareStoreException error = assertThrows(HardwareStoreException.class, () -> loginService.authenticate("unknown", "somePassword"));

    assertEquals(HttpStatus.UNAUTHORIZED, error.getStatus());
    assertEquals("Invalid username or password.", error.getMessage());
    verifyNoInteractions(passwordEncoder);
  }

  @Test
  public void testLoginWithBlankUsername() {
    HardwareStoreException error = assertThrows(HardwareStoreException.class, () -> loginService.authenticate(" ", "somePassword"));

    assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
    verifyNoInteractions(accountRepository, passwordEncoder);
  }
}
