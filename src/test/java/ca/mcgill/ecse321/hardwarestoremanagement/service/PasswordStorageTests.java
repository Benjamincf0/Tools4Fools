package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ca.mcgill.ecse321.hardwarestoremanagement.config.PasswordConfiguration;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

class PasswordStorageTests {
  @Test
  void sharedEncoderUsesDistinctSaltedHashes() {
    var encoder = new PasswordConfiguration().passwordEncoder();
    String first = encoder.encode("secret-pass"), second = encoder.encode("secret-pass");
    assertNotEquals("secret-pass", first);
    assertNotEquals(first, second);
    assertTrue(encoder.matches("secret-pass", first));
    assertTrue(encoder.matches("secret-pass", second));
  }

  @Test
  void sharedEncoderIsCompatibleWithExistingLogin() {
    var encoder = new PasswordConfiguration().passwordEncoder();
    var accounts = mock(AccountRepository.class);
    var account = new Account("alice", encoder.encode("secret-pass"), "alice@example.com");
    when(accounts.findAccountByUsername("alice")).thenReturn(account);
    var login = new LoginService();
    ReflectionTestUtils.setField(login, "accountRepository", accounts);
    ReflectionTestUtils.setField(login, "passwordEncoder", encoder);
    assertSame(account, login.authenticate("alice", "secret-pass"));
    assertThrows(HardwareStoreException.class, () -> login.authenticate("alice", "wrong-password"));
  }

  @Test
  void accountHashNeverAppearsInJsonOrText() throws Exception {
    var account = new Account("alice", "secret-hash", "alice@example.com");
    String json = JsonMapper.builder().build().writeValueAsString(account);
    assertFalse(json.contains("passwordHash"));
    assertFalse(json.contains("secret-hash"));
    assertFalse(account.toString().contains("secret-hash"));
    assertTrue(json.contains("alice"));
  }
}
