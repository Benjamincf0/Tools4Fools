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

@org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WorkshopRegistrationIntegrationTests {
  @Autowired TestRestTemplate client;
  @Autowired AccountRepository accounts;
  @Autowired CustomerRepository customers;
  @Autowired EmployeeRepository employees;
  @Autowired ManagerRepository managers;
  @Autowired WorkshopRepository workshops;
  @Autowired WorkshopRegistrationRepository registrations;
  @Autowired CertificateRepository certificates;
  @Autowired ToolTypeRepository toolTypes;
  @Autowired PaymentRepository payments;
  @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;
  String username;

  @BeforeEach
  void setup() {
    username = "workshop-" + UUID.randomUUID();
  }

  @AfterEach
  void cleanup() {
    certificates.deleteAll();
    registrations.deleteAll();
    payments.deleteAll();
    workshops.deleteAll();
    toolTypes.deleteAll();
    accounts.deleteAll();
    managers.deleteAll();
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

  Workshop upcoming(Employee teacher) {
    Date date = Date.valueOf(LocalDate.now(java.time.ZoneId.of("America/Toronto")).plusDays(3));
    return workshops.save(
        new Workshop(
            date, date, Time.valueOf("10:00:00"), Time.valueOf("12:00:00"), 5, 40, teacher));
  }

  Account employeeAccount(Employee employee, boolean alsoManager) {
    Account account = new Account(username, encoder.encode("secret-pass"), "employee@example.com");
    account.addRole(employee);
    if (alsoManager) account.addRole(managers.save(new Manager()));
    return accounts.save(account);
  }

  @Test
  void existingEmployeeCanRegisterAndReusesPurchaseProfile() {
    Employee employee = employees.save(new Employee());
    employeeAccount(employee, false);
    var first = upcoming(employee);
    var second = upcoming(employee);
    var session = new LoginTestDriver(client).login(username, "secret-pass");
    var body = new HttpEntity<>(new WorkshopDtos.Register("sim-approved"), session.headers());
    var one =
        client.postForEntity(
            "/workshops/" + first.getId() + "/registrations",
            body,
            WorkshopDtos.Registration.class);
    var two =
        client.postForEntity(
            "/workshops/" + second.getId() + "/registrations",
            body,
            WorkshopDtos.Registration.class);
    assertEquals(HttpStatus.CREATED, one.getStatusCode());
    assertEquals(HttpStatus.CREATED, two.getStatusCode());
    assertEquals(1, customers.count());
    assertEquals(
        payments.findPaymentById(one.getBody().paymentId()).getCustomer().getId(),
        payments.findPaymentById(two.getBody().paymentId()).getCustomer().getId());
  }

  @Test
  void employeeWhoIsAlsoManagerCanRegisterWithoutLosingRoles() {
    Employee employee = employees.save(new Employee());
    employeeAccount(employee, true);
    var workshop = upcoming(employee);
    var session = new LoginTestDriver(client).login(username, "secret-pass");
    assertEquals(
        HttpStatus.CREATED,
        client
            .postForEntity(
                "/workshops/" + workshop.getId() + "/registrations",
                new HttpEntity<>(new WorkshopDtos.Register("sim-approved"), session.headers()),
                String.class)
            .getStatusCode());
    assertEquals(1, customers.count());
    assertEquals(1, managers.count());
    assertEquals(1, employees.count());
  }

  @Test
  void declinedEmployeePaymentRollsBackPurchaseProfileAndRegistration() {
    Employee employee = employees.save(new Employee());
    employeeAccount(employee, false);
    var workshop = upcoming(employee);
    var session = new LoginTestDriver(client).login(username, "secret-pass");
    assertEquals(
        HttpStatus.PAYMENT_REQUIRED,
        client
            .postForEntity(
                "/workshops/" + workshop.getId() + "/registrations",
                new HttpEntity<>(new WorkshopDtos.Register("sim-declined"), session.headers()),
                String.class)
            .getStatusCode());
    assertEquals(0, customers.count());
    assertEquals(0, payments.count());
    assertEquals(0, registrations.count());
  }

  @Test
  void managerWithoutCustomerOrEmployeeRoleCannotRegister() {
    var employee = employees.save(new Employee());
    var workshop = upcoming(employee);
    var account = new Account(username, encoder.encode("secret-pass"), "manager@example.com");
    account.addRole(managers.save(new Manager()));
    accounts.save(account);
    var session = new LoginTestDriver(client).login(username, "secret-pass");
    assertEquals(
        HttpStatus.FORBIDDEN,
        client
            .postForEntity(
                "/workshops/" + workshop.getId() + "/registrations",
                new HttpEntity<>(new WorkshopDtos.Register("sim-approved"), session.headers()),
                String.class)
            .getStatusCode());
    assertEquals(0, customers.count());
    assertEquals(0, payments.count());
  }

  @Test
  void employeeCanRecordCompletionForPaidRegistration() {
    Employee employee = employees.save(new Employee());
    employeeAccount(employee, false);
    Customer customer = customers.save(new Customer());
    Workshop workshop = workshops.save(new Workshop(
        Date.valueOf("2020-11-09"), Date.valueOf("2020-11-09"),
        Time.valueOf("10:00:00"), Time.valueOf("12:00:00"), 5, 40, employee));
    ToolType type = toolTypes.save(new ToolType("Workshop tool", 20, true));
    workshop.setTeaches(type);
    workshop = workshops.save(workshop);
    Payment payment = payments.save(new Payment(
        40, Date.valueOf("2020-11-01"), Time.valueOf("10:00:00"), customer, workshop));
    WorkshopRegistration registration = registrations.save(
        new WorkshopRegistration(customer, workshop, payment));
    var session = new LoginTestDriver(client).login(username, "secret-pass");

    var response = client.postForEntity(
        "/workshops/" + workshop.getId() + "/registrations/" + registration.getId() + "/completion",
        new HttpEntity<>(session.headers()),
        WorkshopDtos.Completion.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(registration.getId(), response.getBody().registrationId());
    assertEquals(customer.getId(), response.getBody().customerId());
    assertNotNull(response.getBody().completedAt());
    Certificate certificate = certificates.findCertificateByHolder_IdAndEarnedFrom_Id(
        customer.getId(), workshop.getId());
    assertNotNull(certificate);
    assertEquals(type.getId(), certificate.getCertifiedFor().getId());
    assertEquals(response.getBody().completedAt(), certificate.getDateIssued());
  }
}
