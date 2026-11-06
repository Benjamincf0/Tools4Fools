package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public abstract class AuthenticatedIntegrationTest {

  private static final String USERNAME = "test-employee";
  private static final String PASSWORD = "test-password";

  @Autowired
  protected TestRestTemplate client;

  @Autowired
  private AccountRepository accountRepository;
  @Autowired
  private PasswordEncoder passwordEncoder;

  protected HttpHeaders authHeaders;

  @BeforeEach
  public void logIn() {
    accountRepository.deleteAll();
    accountRepository.save(new Account(USERNAME, passwordEncoder.encode(PASSWORD), "employee@test.com"));
    authHeaders = new LoginTestDriver(client).login(USERNAME, PASSWORD).headers();
  }

  @AfterEach
  public void removeTestAccount() {
    accountRepository.deleteAll();
  }
}
