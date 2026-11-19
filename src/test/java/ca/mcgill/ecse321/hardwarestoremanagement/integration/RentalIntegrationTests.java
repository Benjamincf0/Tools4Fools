package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Date;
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

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ErrorResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolCheckoutRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolConditionEntryDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolReturnRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Certificate;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;
import ca.mcgill.ecse321.hardwarestoremanagement.model.WorkshopRegistration;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CustomerRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CertificateRepository;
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

  @AfterEach
  public void clearDatabase() {
    certificateRepository.deleteAll();
    workshopRegistrationRepository.deleteAll();
    paymentRepository.deleteAll();
    workshopRepository.deleteAll();
    toolReservationRepository.deleteAll();
    rentalRepository.deleteAll();
    toolNoteRepository.deleteAll();
    toolRepository.deleteAll();
    toolTypeRepository.deleteAll();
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
}
