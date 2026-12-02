package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ErrorResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolCheckoutRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolConditionEntryDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolReturnRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount.DiscountRuleType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.EligibleToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Certificate;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;
import ca.mcgill.ecse321.hardwarestoremanagement.model.WorkshopRegistration;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AppliedDiscountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CustomerRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CertificateRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.DiscountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EligibleToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.PaymentRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.RentalRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRegistrationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRepository;

public class RentalIntegrationTests extends AuthenticatedIntegrationTest {

  private static final int UNKNOWN_ID = Integer.MAX_VALUE;
  private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Toronto"));
  private static final Date START = Date.valueOf(TODAY.plusDays(3));
  private static final Date END = Date.valueOf(TODAY.plusDays(4));

  @Autowired
  private ToolTypeRepository toolTypeRepository;
  @Autowired
  private CertificateRepository certificateRepository;
  @Autowired
  private CustomerRepository customerRepository;
  @Autowired
  private PaymentRepository paymentRepository;
  @Autowired
  private WorkshopRepository workshopRepository;
  @Autowired
  private WorkshopRegistrationRepository workshopRegistrationRepository;
  @Autowired
  private ToolRepository toolRepository;
  @Autowired
  private ToolNoteRepository toolNoteRepository;
  @Autowired
  private ToolReservationRepository toolReservationRepository;
  @Autowired
  private RentalRepository rentalRepository;
  @Autowired
  private DiscountRepository discountRepository;
  @Autowired
  private EligibleToolTypeRepository eligibleToolTypeRepository;
  @Autowired
  private AppliedDiscountRepository appliedDiscountRepository;
  @Autowired
  private AccountRepository accountRepository;
  @Autowired
  private PasswordEncoder passwordEncoder;

  private Tool drill;
  private Tool saw;
  private Rental rental;

  @BeforeEach
  public void setUp() {
    clearDatabase();
    ToolType toolType = toolTypeRepository.save(new ToolType("Drill", 24.99, false));
    drill = toolRepository.save(new Tool("001DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, toolType));
    saw = toolRepository.save(new Tool("002DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, toolType));
    rental = rentalRepository.save(new Rental(Date.valueOf("2026-10-01"), Date.valueOf("2026-10-05"), null, null));
    toolReservationRepository.save(new ToolReservation(drill, rental));
    toolReservationRepository.save(new ToolReservation(saw, rental));
  }

  public void clearDatabase() {
    certificateRepository.deleteAll();
    workshopRegistrationRepository.deleteAll();
    paymentRepository.deleteAll();
    workshopRepository.deleteAll();
    toolReservationRepository.deleteAll();
    eligibleToolTypeRepository.deleteAll();
    discountRepository.deleteAll();
    rentalRepository.deleteAll();
    toolNoteRepository.deleteAll();
    toolRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  /**
   * Creating a rental gives the logged-in employee a Customer role. Not part of clearDatabase() because setUp()
   * calls that after logging in, and deleting accounts there would log the test out.
   */
  @AfterEach
  public void removeCustomers() {
    clearDatabase();
    accountRepository.deleteAll();
    customerRepository.deleteAll();
  }

  private void markPickedUp() {
    rental.setDatePickedUp(Date.valueOf("2026-10-01"));
    rental = rentalRepository.save(rental);
  }

  @Test
  public void testGetRental() {
    ResponseEntity<RentalResponseDto> response =
        client.exchange("/rentals/" + rental.getId(), HttpMethod.GET, new HttpEntity<>(authHeaders), RentalResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    RentalResponseDto body = response.getBody();
    assertNotNull(body);
    assertEquals(rental.getId(), body.getId());
    assertFalse(body.isReturned());
    assertEquals(2, body.getTools().size());
  }

  @Test
  public void testGetRentalNotFound() {
    ResponseEntity<ErrorResponseDto> response =
        client.exchange("/rentals/" + UNKNOWN_ID, HttpMethod.GET, new HttpEntity<>(authHeaders), ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Rental " + UNKNOWN_ID + " not found"), response.getBody().getErrors());
  }

  // Tool type availability (GET /tool-types/{id}/availability), which is public, so these send no login

  private String availabilityUrl(int toolTypeId, Object startDate, Object endDate) {
    return "/tool-types/" + toolTypeId + "/availability?startDate=" + startDate + "&endDate=" + endDate;
  }

  @Test
  public void testToolTypeAvailability() {
    // Arrange: one of the two drills is reserved from START to END
    Rental booked = rentalRepository.save(new Rental(START, END, null, null));
    toolReservationRepository.save(new ToolReservation(drill, booked));
    String url = availabilityUrl(drill.getType().getId(), START, END);

    // Act
    ResponseEntity<Boolean> defaultQuantity = client.getForEntity(url, Boolean.class);
    ResponseEntity<Boolean> two = client.getForEntity(url + "&quantity=2", Boolean.class);
    ResponseEntity<Boolean> twoLater = client.getForEntity(
        availabilityUrl(drill.getType().getId(), TODAY.plusDays(5), TODAY.plusDays(6)) + "&quantity=2", Boolean.class);

    // Assert
    assertEquals(HttpStatus.OK, defaultQuantity.getStatusCode());
    assertEquals(true, defaultQuantity.getBody());
    assertEquals(HttpStatus.OK, two.getStatusCode());
    assertEquals(false, two.getBody());
    assertEquals(true, twoLater.getBody());
  }

  @Test
  public void testToolTypeAvailabilityInvalidRequest() {
    int id = drill.getType().getId();

    ResponseEntity<ErrorResponseDto> reversed = client.getForEntity(availabilityUrl(id, END, START), ErrorResponseDto.class);
    ResponseEntity<ErrorResponseDto> noQuantity =
        client.getForEntity(availabilityUrl(id, START, END) + "&quantity=0", ErrorResponseDto.class);
    ResponseEntity<String> missingDates = client.getForEntity("/tool-types/" + id + "/availability", String.class);

    assertEquals(HttpStatus.BAD_REQUEST, reversed.getStatusCode());
    assertEquals(List.of("End date cannot be before the start date"), reversed.getBody().getErrors());
    assertEquals(HttpStatus.BAD_REQUEST, noQuantity.getStatusCode());
    assertEquals(List.of("Quantity must be at least 1"), noQuantity.getBody().getErrors());
    assertEquals(HttpStatus.BAD_REQUEST, missingDates.getStatusCode());
  }

  @Test
  public void testToolTypeAvailabilityNotFound() {
    ResponseEntity<ErrorResponseDto> response =
        client.getForEntity(availabilityUrl(UNKNOWN_ID, START, END), ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
  }

  // Rental list (GET /rentals)

  private ResponseEntity<RentalResponseDto[]> listRentals(String query) {
    return client.exchange("/rentals" + query, HttpMethod.GET, new HttpEntity<>(authHeaders), RentalResponseDto[].class);
  }

  private static List<Integer> ids(ResponseEntity<RentalResponseDto[]> response) {
    return List.of(response.getBody()).stream().map(RentalResponseDto::getId).toList();
  }

  @Test
  public void testListRentalsAwaitingPickup() {
    ResponseEntity<RentalResponseDto[]> response = listRentals("?status=AWAITING_PICKUP");

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(List.of(rental.getId()), ids(response));
    RentalResponseDto body = response.getBody()[0];
    assertEquals(RentalResponseDto.Status.AWAITING_PICKUP, body.getStatus());
    assertEquals(2, body.getTools().size());
    assertNull(body.getCustomerUsername());
    assertTrue(ids(listRentals("?status=CHECKED_OUT")).isEmpty());
  }

  @Test
  public void testListRentalsCheckedOut() {
    markPickedUp();

    ResponseEntity<RentalResponseDto[]> response = listRentals("?status=CHECKED_OUT");

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(List.of(rental.getId()), ids(response));
    assertEquals(RentalResponseDto.Status.CHECKED_OUT, response.getBody()[0].getStatus());
    assertTrue(ids(listRentals("?status=AWAITING_PICKUP")).isEmpty());
  }

  @Test
  public void testListRentalsWithoutStatusExcludesReturned() {
    Rental returned = rentalRepository.save(
        new Rental(Date.valueOf("2026-09-01"), Date.valueOf("2026-09-02"), Date.valueOf("2026-09-01"),
            Date.valueOf("2026-09-02")));

    List<Integer> active = ids(listRentals(""));
    List<Integer> returnedIds = ids(listRentals("?status=RETURNED"));

    assertEquals(List.of(rental.getId()), active);
    assertEquals(List.of(returned.getId()), returnedIds);
  }

  @Test
  public void testListRentalsShowsCustomerUsername() {
    Customer customer = customerRepository.save(new Customer());
    Account account = new Account("rental-customer", passwordEncoder.encode("customer-password"), "customer@test.com");
    account.addRole(customer);
    accountRepository.save(account);
    paymentRepository.save(new Payment(
        20, Date.valueOf("2026-10-01"), java.sql.Time.valueOf("10:00:00"), customer, rental));

    ResponseEntity<RentalResponseDto[]> response = listRentals("?status=AWAITING_PICKUP");

    assertEquals("rental-customer", response.getBody()[0].getCustomerUsername());
    RentalResponseDto details = client.exchange("/rentals/" + rental.getId(), HttpMethod.GET,
        new HttpEntity<>(authHeaders), RentalResponseDto.class).getBody();
    assertEquals("rental-customer", details.getCustomerUsername());
  }

  @Test
  public void testListRentalsInvalidStatus() {
    ResponseEntity<ErrorResponseDto> response =
        client.exchange("/rentals?status=abc", HttpMethod.GET, new HttpEntity<>(authHeaders), ErrorResponseDto.class);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Invalid value for status"), response.getBody().getErrors());
  }

  @Test
  public void testListRentalsRequiresEmployeeRole() {
    assertEquals(HttpStatus.UNAUTHORIZED, client.getForEntity("/rentals", String.class).getStatusCode());

    ResponseEntity<ErrorResponseDto> response = client.exchange("/rentals", HttpMethod.GET,
        new HttpEntity<>(logInWithoutEmployeeRole()), ErrorResponseDto.class);

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(List.of("Only employees can perform this action"), response.getBody().getErrors());
  }

  @Test
  public void testRecordCheckout() {
    ToolCheckoutRequestDto request = new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"),
        List.of(new ToolConditionEntryDto(drill.getId(), ToolCondition.FAIR, "Scuffed casing", false)));

    ResponseEntity<RentalResponseDto> response =
        client.postForEntity("/rentals/" + rental.getId() + "/checkout", new HttpEntity<>(request, authHeaders), RentalResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody().getDatePickedUp());
    assertEquals(Date.valueOf("2026-10-01"), rentalRepository.findRentalById(rental.getId()).getDatePickedUp());
    assertEquals(ToolCondition.FAIR, toolRepository.findToolById(drill.getId()).getCondition());
    List<ToolNote> notes = toolNoteRepository.findByToolId(drill.getId());
    assertEquals(1, notes.size());
    assertEquals("Scuffed casing", notes.get(0).getContents());
    assertEquals(employee.getId(), notes.get(0).getAuthor().getId());
  }

  /** Browsers send and read dates as plain "yyyy-MM-dd" days, which must not shift with the server's time zone. */
  @Test
  public void testDatesAreSentAndReadAsPlainDays() {
    HttpHeaders headers = new HttpHeaders();
    headers.addAll(authHeaders);
    headers.setContentType(MediaType.APPLICATION_JSON);
    String body = "{\"datePickedUp\":\"2026-10-01\",\"tools\":[]}";

    ResponseEntity<String> response =
        client.postForEntity("/rentals/" + rental.getId() + "/checkout", new HttpEntity<>(body, headers), String.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(Date.valueOf("2026-10-01"), rentalRepository.findRentalById(rental.getId()).getDatePickedUp());
    assertTrue(response.getBody().contains("\"startDate\":\"2026-10-01\""), response.getBody());
    assertTrue(response.getBody().contains("\"datePickedUp\":\"2026-10-01\""), response.getBody());
  }

  @Test
  public void testRestrictedToolCheckoutRequiresCompletedWorkshop() {
    saw.getType().setRequiresCertification(true);
    toolTypeRepository.save(saw.getType());
    Customer customer = customerRepository.save(new Customer());
    paymentRepository.save(new Payment(
        20, Date.valueOf("2026-10-01"), java.sql.Time.valueOf("10:00:00"), customer, rental));

    HttpStatus status = checkout(rental, "2026-10-01");

    assertEquals(HttpStatus.FORBIDDEN, status);
    assertNull(rentalRepository.findRentalById(rental.getId()).getDatePickedUp());
  }

  @Test
  public void testRestrictedToolCheckoutAllowedAfterAssociatedWorkshopCompletion() {
    saw.getType().setRequiresCertification(true);
    toolTypeRepository.save(saw.getType());
    Customer customer = customerRepository.save(new Customer());
    paymentRepository.save(new Payment(
        20, Date.valueOf("2026-10-01"), java.sql.Time.valueOf("10:00:00"), customer, rental));
    Workshop workshop = workshopRepository.save(new Workshop(
        Date.valueOf("2020-10-01"), Date.valueOf("2020-10-01"),
        java.sql.Time.valueOf("10:00:00"), java.sql.Time.valueOf("12:00:00"), 5, 40, employee));
    workshop.setTeaches(saw.getType());
    workshop = workshopRepository.save(workshop);
    Payment workshopPayment = paymentRepository.save(new Payment(
        40, Date.valueOf("2020-09-01"), java.sql.Time.valueOf("10:00:00"), customer, workshop));
    WorkshopRegistration registration = new WorkshopRegistration(customer, workshop, workshopPayment);
    workshopRegistrationRepository.save(registration);
    certificateRepository.save(new Certificate(
        Date.valueOf("2020-10-01"), customer, saw.getType(), workshop));

    assertEquals(HttpStatus.OK, checkout(rental, "2026-10-01"));
    assertNotNull(rentalRepository.findRentalById(rental.getId()).getDatePickedUp());
  }

  @Test
  public void testRecordCheckoutAlreadyPickedUp() {
    markPickedUp();
    ToolCheckoutRequestDto request = new ToolCheckoutRequestDto(Date.valueOf("2026-10-02"), List.of());

    ResponseEntity<ErrorResponseDto> response =
        client.postForEntity("/rentals/" + rental.getId() + "/checkout", new HttpEntity<>(request, authHeaders), ErrorResponseDto.class);

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(List.of("Rental " + rental.getId() + " has already been picked up"), response.getBody().getErrors());
    assertEquals(Date.valueOf("2026-10-01"), rentalRepository.findRentalById(rental.getId()).getDatePickedUp());
  }

  @Test
  public void testRecordCheckoutToolOutWithAnotherRental() {
    Rental otherRental = rentalRepository.save(
        new Rental(Date.valueOf("2026-09-28"), Date.valueOf("2026-10-03"), Date.valueOf("2026-09-28"), null));
    toolReservationRepository.save(new ToolReservation(drill, otherRental));
    ToolCheckoutRequestDto request = new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of());

    ResponseEntity<ErrorResponseDto> response =
        client.postForEntity("/rentals/" + rental.getId() + "/checkout", new HttpEntity<>(request, authHeaders), ErrorResponseDto.class);

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(List.of("Tool " + drill.getId() + " is currently checked out with another rental"),
        response.getBody().getErrors());
    assertNull(rentalRepository.findRentalById(rental.getId()).getDatePickedUp());
  }

  @Test
  public void testProcessReturn() {
    markPickedUp();
    ToolReturnRequestDto request = new ToolReturnRequestDto(Date.valueOf("2026-10-04"), List.of(
        new ToolConditionEntryDto(drill.getId(), ToolCondition.GOOD, "Clean", false),
        new ToolConditionEntryDto(saw.getId(), ToolCondition.DAMAGED, "Blade cracked", true)));

    ResponseEntity<RentalResponseDto> response =
        client.postForEntity("/rentals/" + rental.getId() + "/return", new HttpEntity<>(request, authHeaders), RentalResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertTrue(response.getBody().isReturned());
    assertEquals(Date.valueOf("2026-10-04"), rentalRepository.findRentalById(rental.getId()).getDateReturned());
    Tool drillFromDB = toolRepository.findToolById(drill.getId());
    assertEquals(ToolStatus.AWAITING_INSPECTION, drillFromDB.getStatus());
    Tool sawFromDB = toolRepository.findToolById(saw.getId());
    assertEquals(ToolStatus.UNDER_REPAIR, sawFromDB.getStatus());
    assertEquals(ToolCondition.DAMAGED, sawFromDB.getCondition());
    assertEquals("Blade cracked", toolNoteRepository.findByToolId(saw.getId()).get(0).getContents());
  }

  @Test
  public void testProcessReturnMissingTool() {
    markPickedUp();
    ToolReturnRequestDto request = new ToolReturnRequestDto(Date.valueOf("2026-10-04"),
        List.of(new ToolConditionEntryDto(drill.getId(), ToolCondition.GOOD, null, false)));

    ResponseEntity<ErrorResponseDto> response =
        client.postForEntity("/rentals/" + rental.getId() + "/return", new HttpEntity<>(request, authHeaders), ErrorResponseDto.class);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Tool " + saw.getId() + " from rental " + rental.getId() + " is missing from the return"),
        response.getBody().getErrors());
    assertNull(rentalRepository.findRentalById(rental.getId()).getDateReturned());
    assertEquals(ToolStatus.IN_CIRCULATION, toolRepository.findToolById(drill.getId()).getStatus());
    assertTrue(toolNoteRepository.findByToolId(drill.getId()).isEmpty());
  }

  @Test
  public void testProcessReturnInvalidCondition() {
    markPickedUp();
    String body = """
        {"dateReturned": "2026-10-04",
         "tools": [{"toolId": %d, "condition": "BROKEN"}]}""".formatted(drill.getId());

    ResponseEntity<ErrorResponseDto> response = client.postForEntity(
        "/rentals/" + rental.getId() + "/return", new HttpEntity<>(body, authHeaders), ErrorResponseDto.class);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Request body is missing or malformed"), response.getBody().getErrors());
    assertNull(rentalRepository.findRentalById(rental.getId()).getDateReturned());
  }

  private <T> ResponseEntity<T> post(String url, Object body, Class<T> responseType) {
    return client.postForEntity(url, new HttpEntity<>(body, authHeaders), responseType);
  }

  private HttpStatus checkout(Rental target, String date) {
    ToolCheckoutRequestDto request = new ToolCheckoutRequestDto(Date.valueOf(date), List.of());
    return HttpStatus.valueOf(post("/rentals/" + target.getId() + "/checkout", request, String.class).getStatusCode().value());
  }

  @Test
  public void testToolLifecycle() {
    Rental nextRental = rentalRepository.save(new Rental(Date.valueOf("2026-10-01"), Date.valueOf("2026-10-20"), null, null));
    toolReservationRepository.save(new ToolReservation(drill, nextRental));

    assertEquals(HttpStatus.OK, checkout(rental, "2026-10-01"));
    assertEquals(HttpStatus.CONFLICT, checkout(nextRental, "2026-10-02"));

    ToolReturnRequestDto firstReturn = new ToolReturnRequestDto(Date.valueOf("2026-10-04"), List.of(
        new ToolConditionEntryDto(drill.getId(), ToolCondition.FAIR, "Worn", false),
        new ToolConditionEntryDto(saw.getId(), ToolCondition.GOOD, null, false)));
    String firstReturnUrl = "/rentals/" + rental.getId() + "/return";
    assertEquals(HttpStatus.OK, post(firstReturnUrl, firstReturn, RentalResponseDto.class).getStatusCode());
    assertEquals(ToolStatus.AWAITING_INSPECTION, toolRepository.findToolById(drill.getId()).getStatus());
    assertEquals(HttpStatus.CONFLICT, post(firstReturnUrl, firstReturn, ErrorResponseDto.class).getStatusCode());

    assertEquals(HttpStatus.CONFLICT, checkout(nextRental, "2026-10-05"));

    ToolRequestDto directUpdate =
        new ToolRequestDto(drill.getType().getId(), "001DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.FAIR);
    ResponseEntity<ErrorResponseDto> updateResponse = client.exchange("/tools/" + drill.getId(), HttpMethod.PUT,
        new HttpEntity<>(directUpdate, logInAsManager()), ErrorResponseDto.class);
    assertEquals(HttpStatus.CONFLICT, updateResponse.getStatusCode());

    ToolVerificationRequestDto verification =
        new ToolVerificationRequestDto(ToolCondition.FAIR, true, null);
    assertEquals(HttpStatus.OK,
        post("/tools/" + drill.getId() + "/verification", verification, String.class).getStatusCode());

    assertEquals(HttpStatus.OK, checkout(nextRental, "2026-10-06"));

    ToolReturnRequestDto secondReturn = new ToolReturnRequestDto(Date.valueOf("2026-10-07"),
        List.of(new ToolConditionEntryDto(drill.getId(), ToolCondition.DAMAGED, "Chuck broken", true)));
    assertEquals(HttpStatus.OK,
        post("/rentals/" + nextRental.getId() + "/return", secondReturn, String.class).getStatusCode());

    Tool drillFromDB = toolRepository.findToolById(drill.getId());
    assertEquals(ToolStatus.UNDER_REPAIR, drillFromDB.getStatus());
    assertEquals(ToolCondition.DAMAGED, drillFromDB.getCondition());
    assertEquals(3, toolNoteRepository.findByToolId(drill.getId()).size());
  }

  @Test
  public void testProcessReturnKeepsToolRemovedWhileOut() {
    assertEquals(HttpStatus.OK, checkout(rental, "2026-10-01"));
    ResponseEntity<Void> removal = client.exchange("/tools/" + drill.getId(), HttpMethod.DELETE,
        new HttpEntity<>(logInAsManager()), Void.class);
    assertEquals(HttpStatus.NO_CONTENT, removal.getStatusCode());

    ToolReturnRequestDto request = new ToolReturnRequestDto(Date.valueOf("2026-10-04"), List.of(
        new ToolConditionEntryDto(drill.getId(), ToolCondition.GOOD, null, false),
        new ToolConditionEntryDto(saw.getId(), ToolCondition.GOOD, null, false)));

    assertEquals(HttpStatus.OK,
        post("/rentals/" + rental.getId() + "/return", request, String.class).getStatusCode());
    assertEquals(ToolStatus.REMOVED, toolRepository.findToolById(drill.getId()).getStatus());
    assertEquals(ToolStatus.AWAITING_INSPECTION, toolRepository.findToolById(saw.getId()).getStatus());
  }

  @Test
  public void testRequestsWithoutLoginAreRejected() {
    assertEquals(HttpStatus.UNAUTHORIZED, client.getForEntity("/rentals/" + rental.getId(), String.class).getStatusCode());

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    ToolCheckoutRequestDto request = new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of());
    ResponseEntity<String> response = client.postForEntity("/rentals/" + rental.getId() + "/checkout",
        new HttpEntity<>(request, headers), String.class);

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertNull(rentalRepository.findRentalById(rental.getId()).getDatePickedUp());
  }

  @Test
  public void testGetRentalInvalidId() {
    ResponseEntity<ErrorResponseDto> response = client.exchange("/rentals/abc", HttpMethod.GET,
        new HttpEntity<>(authHeaders), ErrorResponseDto.class);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Invalid value for rentalId"), response.getBody().getErrors());
  }

  @Test
  public void testRentalEndpointsRequireEmployeeRole() {
    HttpHeaders nonEmployee = logInWithoutEmployeeRole();
    String url = "/rentals/" + rental.getId();

    ResponseEntity<ErrorResponseDto> getResponse =
        client.exchange(url, HttpMethod.GET, new HttpEntity<>(nonEmployee), ErrorResponseDto.class);
    assertEquals(HttpStatus.FORBIDDEN, getResponse.getStatusCode());
    assertEquals(List.of("Only employees can perform this action"), getResponse.getBody().getErrors());

    ToolCheckoutRequestDto checkout = new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of());
    assertEquals(HttpStatus.FORBIDDEN, client.postForEntity(url + "/checkout", new HttpEntity<>(checkout, nonEmployee),
        ErrorResponseDto.class).getStatusCode());
    assertNull(rentalRepository.findRentalById(rental.getId()).getDatePickedUp());

    markPickedUp();
    ToolReturnRequestDto toolReturn = new ToolReturnRequestDto(Date.valueOf("2026-10-04"), List.of());
    assertEquals(HttpStatus.FORBIDDEN, client.postForEntity(url + "/return", new HttpEntity<>(toolReturn, nonEmployee),
        ErrorResponseDto.class).getStatusCode());
    assertNull(rentalRepository.findRentalById(rental.getId()).getDateReturned());
  }

  // Quotes and new rentals

  private Discount saveBulkDrillDiscount() {
    Discount bulk = discountRepository.save(new Discount(10, 0, DiscountRuleType.TOOL_QUANTITY, 2,
        Date.valueOf(TODAY.minusDays(1)), Date.valueOf(TODAY.plusDays(30)), false, false));
    eligibleToolTypeRepository.save(new EligibleToolType(bulk, drill.getType()));
    return bulk;
  }

  private RentalDtos.CreateRequest createRequest(int quantity, String paymentToken) {
    return new RentalDtos.CreateRequest(drill.getType().getId(), quantity, START, END, paymentToken);
  }

  private void requireCertificationForDrills() {
    ToolType toolType = drill.getType();
    toolType.setRequiresCertification(true);
    toolTypeRepository.save(toolType);
  }

  /** Logs in a separate customer account that holds a certificate for the drill tool type. */
  private HttpHeaders logInAsCertifiedCustomer() {
    Customer customer = customerRepository.save(new Customer());
    Account account = new Account("certified-renter", passwordEncoder.encode("renter-password"), "renter@test.com");
    account.addRole(customer);
    accountRepository.save(account);

    Workshop workshop = new Workshop(Date.valueOf("2026-09-01"), Date.valueOf("2026-09-01"),
        java.sql.Time.valueOf("10:00:00"), java.sql.Time.valueOf("12:00:00"), 5, 40, employee);
    workshop.setTeaches(drill.getType());
    workshop = workshopRepository.save(workshop);
    certificateRepository.save(new Certificate(Date.valueOf("2026-09-01"), customer, drill.getType(), workshop));

    return new LoginTestDriver(client).login("certified-renter", "renter-password").headers();
  }

  @Test
  public void testQuoteRental() {
    RentalDtos.QuoteRequest request = new RentalDtos.QuoteRequest(drill.getType().getId(), 2, START, END);

    ResponseEntity<RentalDtos.QuoteResponse> response =
        post("/rentals/quote", request, RentalDtos.QuoteResponse.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    RentalDtos.QuoteResponse quote = response.getBody();
    assertEquals(2, quote.days());
    assertEquals(99.96, quote.originalPrice()); // 24.99 x 2 tools x 2 days
    assertEquals(99.96, quote.amount());
    assertTrue(quote.discountIds().isEmpty());
    assertEquals(1, rentalRepository.count());
  }

  @Test
  public void testQuoteRentalWithBulkDiscount() {
    Discount bulk = saveBulkDrillDiscount();
    RentalDtos.QuoteRequest request = new RentalDtos.QuoteRequest(drill.getType().getId(), 2, START, END);

    ResponseEntity<RentalDtos.QuoteResponse> response =
        post("/rentals/quote", request, RentalDtos.QuoteResponse.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(89.96, response.getBody().amount());
    assertEquals(List.of(bulk.getId()), response.getBody().discountIds());
  }

  @Test
  public void testQuoteRentalEndBeforeStart() {
    RentalDtos.QuoteRequest request = new RentalDtos.QuoteRequest(drill.getType().getId(), 1, END, START);

    ResponseEntity<ErrorResponseDto> response = post("/rentals/quote", request, ErrorResponseDto.class);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("End date cannot be before the start date"), response.getBody().getErrors());
  }

  @Test
  public void testQuoteRentalToolTypeNotFound() {
    RentalDtos.QuoteRequest request = new RentalDtos.QuoteRequest(UNKNOWN_ID, 1, START, END);

    ResponseEntity<ErrorResponseDto> response = post("/rentals/quote", request, ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Tool type " + UNKNOWN_ID + " not found"), response.getBody().getErrors());
  }

  @Test
  public void testCreateRental() {
    ResponseEntity<RentalDtos.Created> response =
        post("/rentals", createRequest(2, "sim-approved"), RentalDtos.Created.class);

    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    RentalDtos.Created created = response.getBody();
    assertEquals(99.96, created.amount());
    assertEquals(2, created.toolIds().size());
    assertTrue(created.toolIds().containsAll(List.of(drill.getId(), saw.getId())));

    Rental saved = rentalRepository.findRentalById(created.rentalId());
    assertEquals(START, saved.getStartDate());
    assertEquals(END, saved.getEndDate());
    assertEquals(2, toolReservationRepository.findByKeyReservesId(created.rentalId()).size());
    Payment payment = paymentRepository.findPaymentById(created.paymentId());
    assertEquals(99.96, payment.getAmount());
    // The logged-in employee gets a Customer role for their first purchase.
    assertNotNull(payment.getCustomer());
    assertEquals(1, customerRepository.count());
  }

  @Test
  public void testCreateRentalWithBulkDiscount() {
    Discount bulk = saveBulkDrillDiscount();

    ResponseEntity<RentalDtos.Created> response =
        post("/rentals", createRequest(2, "sim-approved"), RentalDtos.Created.class);

    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    assertEquals(99.96, response.getBody().originalPrice());
    assertEquals(89.96, response.getBody().amount());
    assertEquals(89.96, paymentRepository.findPaymentById(response.getBody().paymentId()).getAmount());
    assertTrue(appliedDiscountRepository.existsByKey_Discount_Id(bulk.getId()));
  }

  @Test
  public void testCreateRentalPaymentDeclined() {
    ResponseEntity<ErrorResponseDto> response =
        post("/rentals", createRequest(2, "sim-declined"), ErrorResponseDto.class);

    assertEquals(HttpStatus.PAYMENT_REQUIRED, response.getStatusCode());
    assertEquals(1, rentalRepository.count());
    assertEquals(0, paymentRepository.count());
    assertEquals(0, customerRepository.count());
  }

  @Test
  public void testCreateRentalNotEnoughTools() {
    ResponseEntity<ErrorResponseDto> response =
        post("/rentals", createRequest(3, "sim-approved"), ErrorResponseDto.class);

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(List.of("Only 2 Drill tools are available for these dates"), response.getBody().getErrors());
    assertEquals(0, paymentRepository.count());
  }

  @Test
  public void testCreateRentalToolsAlreadyBooked() {
    assertEquals(HttpStatus.CREATED,
        post("/rentals", createRequest(2, "sim-approved"), RentalDtos.Created.class).getStatusCode());

    ResponseEntity<ErrorResponseDto> response =
        post("/rentals", createRequest(1, "sim-approved"), ErrorResponseDto.class);

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(List.of("Only 0 Drill tools are available for these dates"), response.getBody().getErrors());
    assertEquals(1, paymentRepository.count());
  }

  @Test
  public void testCreateRentalManagerOnlyAccount() {
    ResponseEntity<ErrorResponseDto> response = client.postForEntity("/rentals",
        new HttpEntity<>(createRequest(1, "sim-approved"), logInAsManager()), ErrorResponseDto.class);

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(List.of("Only customers and employees can rent tools"), response.getBody().getErrors());
    assertEquals(0, paymentRepository.count());
  }

  private <T> ResponseEntity<T> getCertification(HttpHeaders headers, Class<T> responseType) {
    return client.exchange("/rentals/certification?toolTypeId=" + drill.getType().getId(), HttpMethod.GET,
        new HttpEntity<>(headers), responseType);
  }

  @Test
  public void testCertification() {
    requireCertificationForDrills();

    ResponseEntity<Boolean> uncertified = getCertification(authHeaders, Boolean.class);
    ResponseEntity<Boolean> certified = getCertification(logInAsCertifiedCustomer(), Boolean.class);

    assertEquals(HttpStatus.OK, uncertified.getStatusCode());
    assertEquals(false, uncertified.getBody());
    assertEquals(HttpStatus.OK, certified.getStatusCode());
    assertEquals(true, certified.getBody());
  }

  @Test
  public void testCertificationWithoutLogin() {
    assertEquals(HttpStatus.UNAUTHORIZED, getCertification(new HttpHeaders(), String.class).getStatusCode());
  }

  @Test
  public void testCreateRentalWithoutRequiredCertificate() {
    requireCertificationForDrills();

    ResponseEntity<ErrorResponseDto> response =
        post("/rentals", createRequest(1, "sim-approved"), ErrorResponseDto.class);

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(List.of("A certificate for Drill is required to rent this tool"), response.getBody().getErrors());
    assertEquals(1, rentalRepository.count());
    assertEquals(0, paymentRepository.count());
    // The Customer role created for the employee is rolled back too.
    assertEquals(0, customerRepository.count());
  }

  @Test
  public void testCreateRentalWithRequiredCertificate() {
    requireCertificationForDrills();
    HttpHeaders certifiedCustomer = logInAsCertifiedCustomer();

    ResponseEntity<RentalDtos.Created> response = client.postForEntity("/rentals",
        new HttpEntity<>(createRequest(1, "sim-approved"), certifiedCustomer), RentalDtos.Created.class);

    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    assertEquals(1, response.getBody().toolIds().size());
    assertEquals(1, paymentRepository.count());
  }
}
