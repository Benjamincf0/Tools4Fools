package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.*;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.*;
import ca.mcgill.ecse321.hardwarestoremanagement.model.*;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.*;
import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;

@org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"test", "demo-payments"})
class WorkshopRegistrationIntegrationTests {
  @Autowired TestRestTemplate client;
  @Autowired AccountRepository accounts;
  @Autowired CustomerRepository customers;
  @Autowired EmployeeRepository employees;
  @Autowired WorkshopRepository workshops;
  @Autowired WorkshopRegistrationRepository registrations;
  @Autowired PaymentRepository payments;
  @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;
  String username;

  @BeforeEach
  void setup() {
    username = "workshop-" + UUID.randomUUID();
  }

  @AfterEach
  void cleanup() {
    registrations.deleteAll();
    payments.deleteAll();
    workshops.deleteAll();
    accounts.deleteAll();
    employees.deleteAll();
    customers.deleteAll();
  }

  void signup() {
    Account account = new Account(username, encoder.encode("secret-pass"), "a@example.com");
    account.addRole(customers.save(new Customer()));
    accounts.save(account);
  }

  @Test
  void browseRegisterPayThenRejectDuplicateAndFullWorkshop() {
    signup();
    Employee teacher = employees.save(new Employee());
    Date date = Date.valueOf(LocalDate.now(java.time.ZoneId.of("America/Toronto")).plusDays(3));
    Workshop workshop =
        workshops.save(
            new Workshop(
                date, date, Time.valueOf("10:00:00"), Time.valueOf("12:00:00"), 1, 49.99, teacher));
    assertEquals(HttpStatus.OK, client.getForEntity("/workshops", String.class).getStatusCode());
    var session = new LoginTestDriver(client).login(username, "secret-pass");
    String url = "/workshops/" + workshop.getId() + "/registrations";
    long before = payments.count();
    assertEquals(
        HttpStatus.PAYMENT_REQUIRED,
        client
            .postForEntity(
                url,
                new HttpEntity<>(new WorkshopDtos.Register("demo-declined"), session.headers()),
                String.class)
            .getStatusCode());
    assertEquals(before, payments.count());
    assertEquals(0, registrations.countByWorkshopId(workshop.getId()));
    var response =
        client.postForEntity(
            url,
            new HttpEntity<>(new WorkshopDtos.Register("demo-approved"), session.headers()),
            WorkshopDtos.Registration.class);
    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    assertEquals(49.99, response.getBody().amount());
    assertEquals(
        HttpStatus.CONFLICT,
        client
            .postForEntity(
                url,
                new HttpEntity<>(new WorkshopDtos.Register("demo-approved"), session.headers()),
                String.class)
            .getStatusCode());
    assertEquals(1, registrations.countByWorkshopId(workshop.getId()));
    username = "second-" + UUID.randomUUID();
    signup();
    var second = new LoginTestDriver(client).login(username, "secret-pass");
    assertEquals(
        HttpStatus.CONFLICT,
        client
            .postForEntity(
                url,
                new HttpEntity<>(new WorkshopDtos.Register("demo-approved"), second.headers()),
                String.class)
            .getStatusCode());
  }

  @Test
  void simultaneousRequestsCannotOversellLastSeat() throws Exception {
    signup();
    var first = new LoginTestDriver(client).login(username, "secret-pass");
    username = "other-" + UUID.randomUUID();
    signup();
    var second = new LoginTestDriver(client).login(username, "secret-pass");
    var teacher = employees.save(new Employee());
    var date = Date.valueOf(LocalDate.now(java.time.ZoneId.of("America/Toronto")).plusDays(3));
    var workshop =
        workshops.save(
            new Workshop(
                date, date, Time.valueOf("10:00:00"), Time.valueOf("12:00:00"), 1, 40, teacher));
    var ready = new java.util.concurrent.CountDownLatch(2);
    var start = new java.util.concurrent.CountDownLatch(1);
    try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
      java.util.List<java.util.concurrent.Future<HttpStatusCode>> results =
          new java.util.ArrayList<>();
      for (var session : java.util.List.of(first, second))
        results.add(
            executor.submit(() -> {
              ready.countDown();
              start.await();
              return client
                  .postForEntity(
                      "/workshops/" + workshop.getId() + "/registrations",
                      new HttpEntity<>(
                          new WorkshopDtos.Register("demo-approved"), session.headers()),
                      String.class)
                  .getStatusCode();
            }));
      assertTrue(ready.await(10, java.util.concurrent.TimeUnit.SECONDS));
      start.countDown();
      var statuses =
          java.util.Set.of(
              results.get(0).get(20, java.util.concurrent.TimeUnit.SECONDS),
              results.get(1).get(20, java.util.concurrent.TimeUnit.SECONDS));
      assertEquals(java.util.Set.of(HttpStatus.CREATED, HttpStatus.CONFLICT), statuses);
      assertEquals(1, registrations.countByWorkshopId(workshop.getId()));
      assertEquals(1, payments.count());
    }
  }
}
