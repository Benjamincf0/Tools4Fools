package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;

import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.LoginRequestDto;

public class LoginTestDriver {

  private final TestRestTemplate client;

  public LoginTestDriver(TestRestTemplate client) {
    this.client = client;
  }

  // Login test driver

  public LoginSession login(String username, String password) {

    // get the CSRF token
    ResponseEntity<Map> csrfResponse = client.getForEntity("/auth/csrf", Map.class);
    assertEquals(HttpStatus.OK, csrfResponse.getStatusCode());

    // prepare the login request headers
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set(HttpHeaders.COOKIE, sessionCookie(csrfResponse.getHeaders()));
    headers.set("X-CSRF-TOKEN", csrfToken(csrfResponse));

    // perform the login
    LoginRequestDto request = new LoginRequestDto();
    request.setUsername(username);
    request.setPassword(password);

    ResponseEntity<Map> loginResponse = client.postForEntity("/auth/login", new HttpEntity<>(request, headers), Map.class);
    assertEquals(HttpStatus.OK, loginResponse.getStatusCode());
    assertNotNull(loginResponse.getBody());

    // use the new cookie from the login response and the new CSRF token
    headers.set(HttpHeaders.COOKIE, sessionCookie(loginResponse.getHeaders()));

    ResponseEntity<Map> newCsrfResponse = client.exchange("/auth/csrf", HttpMethod.GET, new HttpEntity<>(headers), Map.class);
    assertEquals(HttpStatus.OK, newCsrfResponse.getStatusCode());
    headers.set("X-CSRF-TOKEN", csrfToken(newCsrfResponse));

    return new LoginSession(headers, loginResponse.getBody());
  }

  private static String sessionCookie(HttpHeaders headers) {
    String setCookie = headers.getFirst(HttpHeaders.SET_COOKIE);
    assertNotNull(setCookie, "Expected a session cookie");
    return setCookie.split(";", 2)[0];
  }

  private static String csrfToken(ResponseEntity<Map> response) {
    assertNotNull(response.getBody());
    Object token = response.getBody().get("token");
    assertNotNull(token, "Expected a CSRF token");
    return token.toString();
  }

  public record LoginSession(HttpHeaders headers, Map<?, ?> response) {
  }
}
