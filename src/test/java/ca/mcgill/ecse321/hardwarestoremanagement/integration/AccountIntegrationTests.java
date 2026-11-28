package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.*;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.*;
import ca.mcgill.ecse321.hardwarestoremanagement.model.*;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.*;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.*;

@org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AccountIntegrationTests {
  @Autowired TestRestTemplate client;
  @Autowired AccountRepository accounts;
  @Autowired CustomerRepository customers;
  @Autowired EmployeeRepository employees;
  @Autowired ManagerRepository managers;
  @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;
  String username;

  @BeforeEach
  void setup() {
    username = "user-" + UUID.randomUUID();
  }

  @AfterEach
  void cleanup() {
    accounts.deleteAll();
    managers.deleteAll();
    employees.deleteAll();
    customers.deleteAll();
  }

  HttpHeaders anonymous() {
    var response = client.getForEntity("/auth/csrf", Map.class);
    var headers = new HttpHeaders();
    headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
    headers.set(
        HttpHeaders.COOKIE,
        response.getHeaders().getFirst(HttpHeaders.SET_COOKIE).split(";", 2)[0]);
    headers.set("X-CSRF-TOKEN", response.getBody().get("token").toString());
    return headers;
  }

  AccountDtos.Response signup() {
    var response =
        client.postForEntity(
            "/accounts",
            new HttpEntity<>(
                new AccountDtos.Create(username, "secret-pass", "a@example.com"), anonymous()),
            AccountDtos.Response.class);
    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    return response.getBody();
  }

  @Test
  void signupThenLoginNeverReturnsPasswords() {
    var result = signup();
    assertEquals(java.util.List.of("Customer"), result.roles());
    var session = new LoginTestDriver(client).login(username, "secret-pass");
    var me =
        client.exchange(
            "/accounts/me", HttpMethod.GET, new HttpEntity<>(session.headers()), String.class);
    assertEquals(HttpStatus.OK, me.getStatusCode());
    assertFalse(me.getBody().contains("password"));
    assertFalse(me.getBody().contains("$2"));
  }

  @Test
  void unauthenticatedProfileAndMissingCsrfAreRejected() {
    assertEquals(
        HttpStatus.UNAUTHORIZED, client.getForEntity("/accounts/me", String.class).getStatusCode());
    assertEquals(
        HttpStatus.FORBIDDEN,
        client
            .postForEntity(
                "/accounts",
                new AccountDtos.Create(username, "secret-pass", "a@example.com"),
                String.class)
            .getStatusCode());
  }

  @Test
  void duplicateAndInvalidSignupAreRejected() {
    signup();
    assertEquals(
        HttpStatus.CONFLICT,
        client
            .postForEntity(
                "/accounts",
                new HttpEntity<>(
                    new AccountDtos.Create(username, "secret-pass", "a@example.com"), anonymous()),
                String.class)
            .getStatusCode());
    assertEquals(
        HttpStatus.BAD_REQUEST,
        client
            .postForEntity(
                "/accounts",
                new HttpEntity<>(new AccountDtos.Create("", "short", "bad"), anonymous()),
                String.class)
            .getStatusCode());
  }

  @Test
  void employeeCreationRequiresManager() {
    signup();
    var customer = new LoginTestDriver(client).login(username, "secret-pass");
    var body =
        new AccountDtos.Create("employee-" + UUID.randomUUID(), "secret-pass", "e@example.com");
    assertEquals(
        HttpStatus.FORBIDDEN,
        client
            .postForEntity(
                "/accounts/employees", new HttpEntity<>(body, customer.headers()), String.class)
            .getStatusCode());
    Account manager =
        new Account("manager-" + UUID.randomUUID(), encoder.encode("secret-pass"), "m@example.com");
    manager.addRole(managers.save(new Manager()));
    accounts.save(manager);
    var session = new LoginTestDriver(client).login(manager.getUsername(), "secret-pass");
    var response =
        client.postForEntity(
            "/accounts/employees",
            new HttpEntity<>(body, session.headers()),
            AccountDtos.Response.class);
    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    assertTrue(response.getBody().roles().contains("Employee"));
  }

  @Test
  void employeeListingRequiresManagerAndReturnsEmployeeRoleIds() {
    signup();
    var customer = new LoginTestDriver(client).login(username, "secret-pass");
    assertEquals(
        HttpStatus.FORBIDDEN,
        client
            .exchange(
                "/accounts/employees",
                HttpMethod.GET,
                new HttpEntity<>(customer.headers()),
                String.class)
            .getStatusCode());
    Account employee =
        new Account("employee-" + UUID.randomUUID(), encoder.encode("secret-pass"), "e@example.com");
    Employee role = employees.save(new Employee());
    employee.addRole(role);
    accounts.save(employee);
    Account manager =
        new Account("manager-" + UUID.randomUUID(), encoder.encode("secret-pass"), "m@example.com");
    manager.addRole(managers.save(new Manager()));
    accounts.save(manager);
    var session = new LoginTestDriver(client).login(manager.getUsername(), "secret-pass");
    var response =
        client.exchange(
            "/accounts/employees",
            HttpMethod.GET,
            new HttpEntity<>(session.headers()),
            AccountDtos.EmployeeSummary[].class);
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertTrue(
        java.util.List.of(response.getBody())
            .contains(new AccountDtos.EmployeeSummary(role.getId(), employee.getUsername())));
    assertFalse(
        java.util.List.of(response.getBody()).stream()
            .anyMatch(e -> e.username().equals(manager.getUsername())));
  }

  @Test
  void passwordUpdateInvalidatesSessionAndAllowsNewLogin() {
    signup();
    var session = new LoginTestDriver(client).login(username, "secret-pass");
    var response =
        client.exchange(
            "/accounts/me/password",
            HttpMethod.PATCH,
            new HttpEntity<>(
                new AccountDtos.Password("secret-pass", "new-password"), session.headers()),
            String.class);
    assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    assertEquals(
        HttpStatus.UNAUTHORIZED,
        client
            .exchange(
                "/accounts/me", HttpMethod.GET, new HttpEntity<>(session.headers()), String.class)
            .getStatusCode());
    new LoginTestDriver(client).login(username, "new-password");
  }

  @Test
  void profileUpdateChangesOwnAccountAndUsernameRequiresRelogin() {
    signup();
    var session = new LoginTestDriver(client).login(username, "secret-pass");
    var body = new AccountDtos.Profile(username + "-renamed", "new@example.com", "secret-pass");
    var response =
        client.exchange(
            "/accounts/me",
            HttpMethod.PATCH,
            new HttpEntity<>(body, session.headers()),
            AccountDtos.Response.class);
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals("new@example.com", response.getBody().email());
    assertEquals(
        HttpStatus.UNAUTHORIZED,
        client
            .exchange(
                "/accounts/me", HttpMethod.GET, new HttpEntity<>(session.headers()), String.class)
            .getStatusCode());
    new LoginTestDriver(client).login(body.username(), "secret-pass");
  }

  @Test
  void renamedUsernameCannotGiveAnOldSessionAccessToAnotherAccount() {
    var original = signup();
    var browserOne = new LoginTestDriver(client).login(username, "secret-pass");
    var browserTwo = new LoginTestDriver(client).login(username, "secret-pass");
    var renamed =
        new AccountDtos.Profile(username + "-renamed", "renamed@example.com", "secret-pass");
    assertEquals(
        HttpStatus.OK,
        client
            .exchange(
                "/accounts/me",
                HttpMethod.PATCH,
                new HttpEntity<>(renamed, browserOne.headers()),
                AccountDtos.Response.class)
            .getStatusCode());
    var replacement = signup();
    assertNotEquals(original.id(), replacement.id());
    assertEquals(
        HttpStatus.UNAUTHORIZED,
        client
            .exchange(
                "/accounts/me",
                HttpMethod.GET,
                new HttpEntity<>(browserTwo.headers()),
                String.class)
            .getStatusCode());
    new LoginTestDriver(client).login(renamed.username(), "secret-pass");
  }

  @Test
  void passwordChangeRevokesOtherSessionsWithoutAffectingOtherAccounts() {
    signup();
    var first = new LoginTestDriver(client).login(username, "secret-pass");
    var second = new LoginTestDriver(client).login(username, "secret-pass");
    username = "unrelated-" + UUID.randomUUID();
    signup();
    var unrelated = new LoginTestDriver(client).login(username, "secret-pass");
    assertEquals(
        HttpStatus.NO_CONTENT,
        client
            .exchange(
                "/accounts/me/password",
                HttpMethod.PATCH,
                new HttpEntity<>(
                    new AccountDtos.Password("secret-pass", "new-password"), first.headers()),
                String.class)
            .getStatusCode());
    assertEquals(
        HttpStatus.UNAUTHORIZED,
        client
            .exchange(
                "/accounts/me", HttpMethod.GET, new HttpEntity<>(second.headers()), String.class)
            .getStatusCode());
    assertEquals(
        HttpStatus.OK,
        client
            .exchange(
                "/accounts/me", HttpMethod.GET, new HttpEntity<>(unrelated.headers()), String.class)
            .getStatusCode());
  }

  @Test
  void oversizedEmailReturnsValidationErrorForSignupAndProfileUpdate() {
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
        HttpStatus.BAD_REQUEST,
        client
            .postForEntity(
                "/accounts",
                new HttpEntity<>(
                    new AccountDtos.Create(username, "secret-pass", email), anonymous()),
                String.class)
            .getStatusCode());
    assertNull(accounts.findAccountByUsername(username));
    signup();
    var session = new LoginTestDriver(client).login(username, "secret-pass");
    assertEquals(
        HttpStatus.BAD_REQUEST,
        client
            .exchange(
                "/accounts/me",
                HttpMethod.PATCH,
                new HttpEntity<>(new AccountDtos.Profile(username, email, null), session.headers()),
                String.class)
            .getStatusCode());
    assertEquals("a@example.com", accounts.findAccountByUsername(username).getEmail());
  }
}
