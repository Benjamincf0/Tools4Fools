package ca.mcgill.ecse321.hardwarestoremanagement.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ca.mcgill.ecse321.hardwarestoremanagement.model.*;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class ManagerBootstrapTests {
  @Test
  void configuredManagerGetsHashAndOnlyManagerRole() {
    var accounts = mock(AccountRepository.class);
    var managers = mock(ManagerRepository.class);
    var encoder = new BCryptPasswordEncoder(4);
    when(managers.save(any())).thenAnswer(i -> i.getArgument(0));
    new ManagerBootstrap(accounts, managers, encoder, "manager", "secret-pass", "m@example.com")
        .run(null);
    var saved = org.mockito.ArgumentCaptor.forClass(Account.class);
    verify(accounts).save(saved.capture());
    assertTrue(encoder.matches("secret-pass", saved.getValue().getPasswordHash()));
    assertEquals(1, saved.getValue().numberOfRole());
    assertTrue(saved.getValue().getRole(0) instanceof Manager);
  }

  @Test
  void existingManagerIsNeverReplaced() {
    var accounts = mock(AccountRepository.class);
    var managers = mock(ManagerRepository.class);
    when(managers.count()).thenReturn(1L);
    new ManagerBootstrap(accounts, managers, new BCryptPasswordEncoder(4), "manager", "", "bad")
        .run(null);
    verifyNoInteractions(accounts);
    verify(managers, never()).save(any());
  }

  @Test
  void existingUsernameCannotBePromotedByBootstrap() {
    var accounts = mock(AccountRepository.class);
    var managers = mock(ManagerRepository.class);
    when(accounts.findAccountByUsername("manager")).thenReturn(new Account());
    assertThrows(
        IllegalStateException.class,
        () ->
            new ManagerBootstrap(
                    accounts,
                    managers,
                    new BCryptPasswordEncoder(4),
                    "manager",
                    "secret-pass",
                    "m@example.com")
                .run(null));
    verify(accounts, never()).save(any());
    verify(managers, never()).save(any());
  }

  @Test
  void missingBootstrapPasswordFailsWithoutWritingData() {
    var accounts = mock(AccountRepository.class);
    var managers = mock(ManagerRepository.class);
    assertThrows(
        IllegalStateException.class,
        () ->
            new ManagerBootstrap(
                    accounts,
                    managers,
                    new BCryptPasswordEncoder(4),
                    "manager",
                    "",
                    "m@example.com")
                .run(null));
    verifyNoInteractions(accounts);
    verify(managers, never()).save(any());
  }

  @Test
  void oversizedBootstrapEmailFailsWithoutWritingData() {
    var accounts = mock(AccountRepository.class);
    var managers = mock(ManagerRepository.class);
    String email =
        "a".repeat(64)
            + "@"
            + "b".repeat(63)
            + "."
            + "c".repeat(63)
            + "."
            + "d".repeat(63)
            + ".com";
    assertThrows(
        IllegalStateException.class,
        () ->
            new ManagerBootstrap(
                    accounts,
                    managers,
                    new BCryptPasswordEncoder(4),
                    "manager",
                    "secret-pass",
                    email)
                .run(null));
    verifyNoInteractions(accounts);
    verify(managers, never()).save(any());
  }
}
