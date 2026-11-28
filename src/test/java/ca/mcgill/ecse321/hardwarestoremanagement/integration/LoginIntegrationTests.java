package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.LoginRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;

// HTTP integration tests of the REST endpoints

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public class LoginIntegrationTests {
  @Autowired
  private TestRestTemplate client;

  @Autowired
  private AccountRepository accountRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  private Account account;

  @AfterEach
  public void removeAccount() {
    if (account != null) {
      accountRepository.deleteById(account.getId());
    }
  }

  @Test
  public void testSuccessfulLoginAndLogout() {
    String password = "test-password";
    String username = "login-test-" + UUID.randomUUID();
    account = accountRepository.save(
      new Account(username, passwordEncoder.encode(password), "test@example.com")
    );

    LoginTestDriver.LoginSession session = new LoginTestDriver(client).login(username, password);
    assertEquals(account.getId(), session.response().get("id"));
    assertEquals(username, session.response().get("username"));
    assertEquals(List.of(), session.response().get("roles"));
    assertFalse(session.response().containsKey("passwordHash"));

    HttpHeaders sessionHeaders = session.headers();

    ResponseEntity<String> protectedResponse = client.exchange(
      "/tools", HttpMethod.GET, new HttpEntity<>(sessionHeaders), String.class
    );
    assertEquals(HttpStatus.OK, protectedResponse.getStatusCode());

    ResponseEntity<Void> logoutResponse = client.exchange(
      "/auth/logout", HttpMethod.POST, new HttpEntity<>(sessionHeaders), Void.class
    );
    assertEquals(HttpStatus.NO_CONTENT, logoutResponse.getStatusCode());

    sessionHeaders.remove("X-CSRF-TOKEN");
    ResponseEntity<String> afterLogout = client.exchange(
      "/tools", HttpMethod.GET, new HttpEntity<>(sessionHeaders), String.class
    );
    assertEquals(HttpStatus.UNAUTHORIZED, afterLogout.getStatusCode());
  }

  @Test
  public void testLogoutWithoutCsrfToken() {
    String password = "test-password";
    String username = "logout-test-" + UUID.randomUUID();
    account = accountRepository.save(
      new Account(username, passwordEncoder.encode(password), "test@example.com")
    );

    HttpHeaders headers = new LoginTestDriver(client).login(username, password).headers();
    headers.remove("X-CSRF-TOKEN");

    ResponseEntity<Void> logoutResponse = client.exchange(
      "/auth/logout", HttpMethod.POST, new HttpEntity<>(headers), Void.class
    );
    assertEquals(HttpStatus.FORBIDDEN, logoutResponse.getStatusCode());

    ResponseEntity<String> stillLoggedIn = client.exchange(
      "/tools", HttpMethod.GET, new HttpEntity<>(headers), String.class
    );
    assertEquals(HttpStatus.OK, stillLoggedIn.getStatusCode());
  }

  @Test
  public void testWrongPassword() {
    String username = "login-test-" + UUID.randomUUID();
    account = accountRepository.save(
      new Account(username, passwordEncoder.encode("correct-password"), "test@example.com")
    );

    ResponseEntity<Map> csrfResponse = client.getForEntity("/auth/csrf", Map.class);
    String cookie = csrfResponse.getHeaders().getFirst(HttpHeaders.SET_COOKIE).split(";", 2)[0];
    String csrfToken = (String) csrfResponse.getBody().get("token");

    LoginRequestDto login = new LoginRequestDto();
    login.setUsername(username);
    login.setPassword("wrong-password");

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set(HttpHeaders.COOKIE, cookie);
    headers.set("X-CSRF-TOKEN", csrfToken);

    ResponseEntity<String> response = client.postForEntity(
      "/auth/login", new HttpEntity<>(login, headers), String.class
    );
    assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());

    headers.remove("X-CSRF-TOKEN");
    ResponseEntity<String> protectedResponse = client.exchange(
      "/tools", HttpMethod.GET, new HttpEntity<>(headers), String.class
    );
    assertEquals(HttpStatus.UNAUTHORIZED, protectedResponse.getStatusCode());
  }

  @Test
  public void testBlankUsername() {
    ResponseEntity<Map> csrfResponse = client.getForEntity("/auth/csrf", Map.class);
    String cookie = csrfResponse.getHeaders().getFirst(HttpHeaders.SET_COOKIE).split(";", 2)[0];
    String csrfToken = (String) csrfResponse.getBody().get("token");

    LoginRequestDto login = new LoginRequestDto();
    login.setUsername(" ");
    login.setPassword("test-password");

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set(HttpHeaders.COOKIE, cookie);
    headers.set("X-CSRF-TOKEN", csrfToken);

    ResponseEntity<String> response = client.postForEntity(
      "/auth/login", new HttpEntity<>(login, headers), String.class
    );
    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
  }
}
