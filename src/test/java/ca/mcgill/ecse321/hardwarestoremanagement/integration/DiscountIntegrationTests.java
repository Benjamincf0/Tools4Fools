package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.DiscountRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.DiscountResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ErrorResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.IncentiveProgressDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Certificate;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount.DiscountRuleType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Manager;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.UserRole;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AppliedDiscountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CertificateRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CustomerRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.DiscountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EligibleToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EmployeeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ManagerRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.PaymentRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRegistrationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public class DiscountIntegrationTests {

  private static final String PASSWORD = "secret-pass";
  private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Toronto"));

  @Autowired
  private TestRestTemplate client;
  @Autowired
  private PasswordEncoder encoder;
  @Autowired
  private AccountRepository accounts;
  @Autowired
  private CustomerRepository customers;
  @Autowired
  private EmployeeRepository employees;
  @Autowired
  private ManagerRepository managers;
  @Autowired
  private DiscountRepository discounts;
  @Autowired
  private EligibleToolTypeRepository eligibleToolTypes;
  @Autowired
  private AppliedDiscountRepository appliedDiscounts;
  @Autowired
  private ToolTypeRepository toolTypes;
  @Autowired
  private WorkshopRepository workshops;
  @Autowired
  private WorkshopRegistrationRepository registrations;
  @Autowired
  private PaymentRepository payments;
  @Autowired
  private CertificateRepository certificates;

  private HttpHeaders manager;
  private HttpHeaders customerHeaders;
  private Customer customer;

  @BeforeEach
  public void setUp() {
    String suffix = UUID.randomUUID().toString().substring(0, 8);
    manager = logIn("manager-" + suffix, managers.save(new Manager()));
    customer = customers.save(new Customer());
    customerHeaders = logIn("customer-" + suffix, customer);
  }

  @AfterEach
  public void cleanUp() {
    appliedDiscounts.deleteAll();
    registrations.deleteAll();
    payments.deleteAll();
    certificates.deleteAll();
    eligibleToolTypes.deleteAll();
    discounts.deleteAll();
    workshops.deleteAll();
    toolTypes.deleteAll();
    accounts.deleteAll();
    managers.deleteAll();
    employees.deleteAll();
    customers.deleteAll();
  }

  private HttpHeaders logIn(String username, UserRole role) {
    Account account = new Account(username, encoder.encode(PASSWORD), username + "@test.com");
    account.addRole(role);
    accounts.save(account);
    return new LoginTestDriver(client).login(username, PASSWORD).headers();
  }

  private static DiscountRequestDto workshopIncentive(double percentage, double threshold) {
    return new DiscountRequestDto(percentage, 0, DiscountRuleType.WORKSHOPS_ATTENDED_IN_LAST_YEAR, threshold,
        Date.valueOf(TODAY.minusDays(1)), Date.valueOf(TODAY.plusDays(30)), false, true, List.of());
  }

  private <T> ResponseEntity<T> send(HttpMethod method, String url, Object body, HttpHeaders headers,
      Class<T> responseType) {
    return client.exchange(url, method, new HttpEntity<>(body, headers), responseType);
  }

  private DiscountResponseDto createIncentive(DiscountRequestDto request) {
    ResponseEntity<DiscountResponseDto> response =
        send(HttpMethod.POST, "/discounts", request, manager, DiscountResponseDto.class);
    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    return response.getBody();
  }

  private Workshop workshopOn(LocalDate date, double price) {
    Employee teacher = employees.save(new Employee());
    return workshops.save(new Workshop(Date.valueOf(date), Date.valueOf(date), Time.valueOf("10:00:00"),
        Time.valueOf("12:00:00"), 10, price, teacher));
  }

  @Test
  public void testCreateDiscount() {
    ToolType drill = toolTypes.save(new ToolType("Drill-" + UUID.randomUUID(), 24.99, false));
    DiscountRequestDto request = new DiscountRequestDto(0, 5, DiscountRuleType.TOOLS_RENTED_IN_LAST_MONTH, 3,
        Date.valueOf(TODAY), Date.valueOf(TODAY.plusDays(30)), true, false, List.of(drill.getId()));

    DiscountResponseDto created = createIncentive(request);

    assertEquals(5, created.fixedDiscount());
    assertEquals(List.of(drill.getId()), created.eligibleToolTypeIds());
    assertNotNull(discounts.findDiscountById(created.id()));
    assertEquals(1, eligibleToolTypes.findByKey_Discount_Id(created.id()).size());
  }

  @Test
  public void testCreateDiscountInvalid() {
    DiscountRequestDto request = new DiscountRequestDto(10, 0, DiscountRuleType.TOOL_QUANTITY, 2,
        Date.valueOf(TODAY), Date.valueOf(TODAY.plusDays(1)), false, true, List.of());

    ResponseEntity<ErrorResponseDto> response =
        send(HttpMethod.POST, "/discounts", request, manager, ErrorResponseDto.class);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Rule type must be TOOLS_RENTED_IN_LAST_MONTH or WORKSHOPS_ATTENDED_IN_LAST_YEAR"),
        response.getBody().getErrors());
    assertEquals(0, discounts.count());
  }

  @Test
  public void testCreateDiscountNotManager() {
    ResponseEntity<ErrorResponseDto> response =
        send(HttpMethod.POST, "/discounts", workshopIncentive(10, 1), customerHeaders, ErrorResponseDto.class);

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(0, discounts.count());
  }

  @Test
  public void testGetDiscounts() {
    DiscountResponseDto created = createIncentive(workshopIncentive(10, 1));

    ResponseEntity<DiscountResponseDto[]> response =
        send(HttpMethod.GET, "/discounts", null, manager, DiscountResponseDto[].class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(1, response.getBody().length);
    assertEquals(created.id(), response.getBody()[0].id());
  }

  @Test
  public void testGetDiscountsNotManager() {
    ResponseEntity<ErrorResponseDto> response =
        send(HttpMethod.GET, "/discounts", null, customerHeaders, ErrorResponseDto.class);

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
  }

  @Test
  public void testGetDiscount() {
    DiscountResponseDto created = createIncentive(workshopIncentive(10, 1));

    ResponseEntity<DiscountResponseDto> response =
        send(HttpMethod.GET, "/discounts/" + created.id(), null, manager, DiscountResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(10, response.getBody().percentageDiscount());
  }

  @Test
  public void testGetDiscountNotFound() {
    ResponseEntity<ErrorResponseDto> response =
        send(HttpMethod.GET, "/discounts/" + Integer.MAX_VALUE, null, manager, ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
  }

  @Test
  public void testUpdateDiscount() {
    DiscountResponseDto created = createIncentive(workshopIncentive(10, 1));

    ResponseEntity<DiscountResponseDto> response = send(HttpMethod.PUT, "/discounts/" + created.id(),
        workshopIncentive(20, 3), manager, DiscountResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    Discount saved = discounts.findDiscountById(created.id());
    assertEquals(20, saved.getPercentageDiscount());
    assertEquals(3, saved.getThreshold());
  }

  @Test
  public void testUpdateDiscountInvalid() {
    DiscountResponseDto created = createIncentive(workshopIncentive(10, 1));

    ResponseEntity<ErrorResponseDto> response = send(HttpMethod.PUT, "/discounts/" + created.id(),
        workshopIncentive(10, 0), manager, ErrorResponseDto.class);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(1, discounts.findDiscountById(created.id()).getThreshold());
  }

  @Test
  public void testDeleteUnusedDiscount() {
    DiscountResponseDto created = createIncentive(workshopIncentive(10, 1));

    ResponseEntity<Void> response =
        send(HttpMethod.DELETE, "/discounts/" + created.id(), null, manager, Void.class);

    assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    assertEquals(null, discounts.findDiscountById(created.id()));
  }

  @Test
  public void testDeleteDiscountNotFound() {
    ResponseEntity<ErrorResponseDto> response =
        send(HttpMethod.DELETE, "/discounts/" + Integer.MAX_VALUE, null, manager, ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
  }

  @Test
  public void testMyIncentivesNotCustomer() {
    ResponseEntity<ErrorResponseDto> response =
        send(HttpMethod.GET, "/discounts/my-incentives", null, manager, ErrorResponseDto.class);

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(List.of("Only customers can perform this action"), response.getBody().getErrors());
  }

  @Test
  public void testLoyaltyDiscountFromProgressToPayment() {
    DiscountResponseDto incentive = createIncentive(workshopIncentive(10, 1));

    IncentiveProgressDto[] before =
        send(HttpMethod.GET, "/discounts/my-incentives", null, customerHeaders, IncentiveProgressDto[].class)
            .getBody();
    assertEquals(1, before.length);
    assertEquals(0, before[0].current());
    assertFalse(before[0].qualified());

    ToolType drill = toolTypes.save(new ToolType("Drill-" + UUID.randomUUID(), 24.99, true));
    certificates.save(new Certificate(Date.valueOf(TODAY.minusDays(10)), customer, drill,
        workshopOn(TODAY.minusDays(10), 30)));

    IncentiveProgressDto[] after =
        send(HttpMethod.GET, "/discounts/my-incentives", null, customerHeaders, IncentiveProgressDto[].class)
            .getBody();
    assertEquals(1, after[0].current());
    assertTrue(after[0].qualified());

    Workshop upcoming = workshopOn(TODAY.plusDays(3), 50);
    ResponseEntity<WorkshopDtos.Registration> registration = send(HttpMethod.POST,
        "/workshops/" + upcoming.getId() + "/registrations", new WorkshopDtos.Register("sim-approved"),
        customerHeaders, WorkshopDtos.Registration.class);

    assertEquals(HttpStatus.CREATED, registration.getStatusCode());
    assertEquals(45, registration.getBody().amount());
    assertEquals(50, registration.getBody().originalPrice());
    Payment payment = payments.findPaymentById(registration.getBody().paymentId());
    assertEquals(45, payment.getAmount());
    assertTrue(appliedDiscounts.existsByKey_Discount_Id(incentive.id()));

    ResponseEntity<DiscountResponseDto> ended =
        send(HttpMethod.DELETE, "/discounts/" + incentive.id(), null, manager, DiscountResponseDto.class);
    assertEquals(HttpStatus.OK, ended.getStatusCode());
    assertEquals(Date.valueOf(TODAY), discounts.findDiscountById(incentive.id()).getEndDate());

    // Ended today, so it no longer applies even later the same day.
    IncentiveProgressDto[] afterEnding =
        send(HttpMethod.GET, "/discounts/my-incentives", null, customerHeaders, IncentiveProgressDto[].class)
            .getBody();
    assertEquals(0, afterEnding.length);

    Workshop sameDay = workshopOn(TODAY.plusDays(4), 50);
    ResponseEntity<WorkshopDtos.Registration> fullPrice = send(HttpMethod.POST,
        "/workshops/" + sameDay.getId() + "/registrations", new WorkshopDtos.Register("sim-approved"),
        customerHeaders, WorkshopDtos.Registration.class);
    assertEquals(HttpStatus.CREATED, fullPrice.getStatusCode());
    assertEquals(50, fullPrice.getBody().amount());
    assertEquals(50, fullPrice.getBody().originalPrice());
    assertEquals(1, appliedDiscounts.count());
  }
}
