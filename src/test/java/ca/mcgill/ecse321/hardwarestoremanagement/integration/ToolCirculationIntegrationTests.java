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
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ErrorResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolCheckoutRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolConditionEntryDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolNoteResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolReturnRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EmployeeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.RentalRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public class ToolCirculationIntegrationTests {

  private static final int UNKNOWN_ID = Integer.MAX_VALUE;

  @Autowired
  private TestRestTemplate client;

  @Autowired
  private ToolTypeRepository toolTypeRepository;
  @Autowired
  private ToolRepository toolRepository;
  @Autowired
  private ToolNoteRepository toolNoteRepository;
  @Autowired
  private ToolReservationRepository toolReservationRepository;
  @Autowired
  private RentalRepository rentalRepository;
  @Autowired
  private EmployeeRepository employeeRepository;

  private Tool drill;
  private Tool saw;
  private Employee employee;
  private Rental rental;

  @BeforeEach
  public void setUp() {
    clearDatabase();
    ToolType toolType = toolTypeRepository.save(new ToolType("Drill", 24.99, false));
    drill = toolRepository.save(new Tool("001DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, toolType));
    saw = toolRepository.save(new Tool("002DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, toolType));
    employee = employeeRepository.save(new Employee());
    rental = rentalRepository.save(new Rental(Date.valueOf("2026-10-01"), Date.valueOf("2026-10-05"), null, null));
    toolReservationRepository.save(new ToolReservation(drill, rental));
    toolReservationRepository.save(new ToolReservation(saw, rental));
  }

  @AfterEach
  public void clearDatabase() {
    toolReservationRepository.deleteAll();
    rentalRepository.deleteAll();
    toolNoteRepository.deleteAll();
    toolRepository.deleteAll();
    employeeRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  private void markPickedUp() {
    rental.setDatePickedUp(Date.valueOf("2026-10-01"));
    rental = rentalRepository.save(rental);
  }

  @Test
  public void testGetRental() {
    ResponseEntity<RentalResponseDto> response =
        client.getForEntity("/rentals/" + rental.getId(), RentalResponseDto.class);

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
        client.getForEntity("/rentals/" + UNKNOWN_ID, ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Rental " + UNKNOWN_ID + " not found"), response.getBody().getErrors());
  }

  @Test
  public void testRecordCheckout() {
    ToolCheckoutRequestDto request = new ToolCheckoutRequestDto(employee.getId(), Date.valueOf("2026-10-01"),
        List.of(new ToolConditionEntryDto(drill.getId(), ToolCondition.FAIR, "Scuffed casing", false)));

    ResponseEntity<RentalResponseDto> response =
        client.postForEntity("/rentals/" + rental.getId() + "/checkout", request, RentalResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody().getDatePickedUp());
    assertEquals(Date.valueOf("2026-10-01"), rentalRepository.findRentalById(rental.getId()).getDatePickedUp());
    assertEquals(ToolCondition.FAIR, toolRepository.findToolById(drill.getId()).getCondition());
    List<ToolNote> notes = toolNoteRepository.findByToolId(drill.getId());
    assertEquals(1, notes.size());
    assertEquals("Scuffed casing", notes.get(0).getContents());
  }

  @Test
  public void testRecordCheckoutAlreadyPickedUp() {
    markPickedUp();
    ToolCheckoutRequestDto request = new ToolCheckoutRequestDto(employee.getId(), Date.valueOf("2026-10-02"), List.of());

    ResponseEntity<ErrorResponseDto> response =
        client.postForEntity("/rentals/" + rental.getId() + "/checkout", request, ErrorResponseDto.class);

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(List.of("Rental " + rental.getId() + " has already been picked up"), response.getBody().getErrors());
    assertEquals(Date.valueOf("2026-10-01"), rentalRepository.findRentalById(rental.getId()).getDatePickedUp());
  }

  @Test
  public void testRecordCheckoutToolOutWithAnotherRental() {
    Rental otherRental = rentalRepository.save(
        new Rental(Date.valueOf("2026-09-28"), Date.valueOf("2026-10-03"), Date.valueOf("2026-09-28"), null));
    toolReservationRepository.save(new ToolReservation(drill, otherRental));
    ToolCheckoutRequestDto request = new ToolCheckoutRequestDto(employee.getId(), Date.valueOf("2026-10-01"), List.of());

    ResponseEntity<ErrorResponseDto> response =
        client.postForEntity("/rentals/" + rental.getId() + "/checkout", request, ErrorResponseDto.class);

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(List.of("Tool " + drill.getId() + " is currently checked out with another rental"),
        response.getBody().getErrors());
    assertNull(rentalRepository.findRentalById(rental.getId()).getDatePickedUp());
  }

  @Test
  public void testProcessReturn() {
    markPickedUp();
    ToolReturnRequestDto request = new ToolReturnRequestDto(employee.getId(), Date.valueOf("2026-10-04"), List.of(
        new ToolConditionEntryDto(drill.getId(), ToolCondition.GOOD, "Clean", false),
        new ToolConditionEntryDto(saw.getId(), ToolCondition.DAMAGED, "Blade cracked", true)));

    ResponseEntity<RentalResponseDto> response =
        client.postForEntity("/rentals/" + rental.getId() + "/return", request, RentalResponseDto.class);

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
    ToolReturnRequestDto request = new ToolReturnRequestDto(employee.getId(), Date.valueOf("2026-10-04"),
        List.of(new ToolConditionEntryDto(drill.getId(), ToolCondition.GOOD, null, false)));

    ResponseEntity<ErrorResponseDto> response =
        client.postForEntity("/rentals/" + rental.getId() + "/return", request, ErrorResponseDto.class);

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
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    String body = """
        {"employeeId": %d, "dateReturned": "2026-10-04",
         "tools": [{"toolId": %d, "condition": "BROKEN"}]}""".formatted(employee.getId(), drill.getId());

    ResponseEntity<ErrorResponseDto> response = client.postForEntity(
        "/rentals/" + rental.getId() + "/return", new HttpEntity<>(body, headers), ErrorResponseDto.class);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Request body is missing or malformed"), response.getBody().getErrors());
    assertNull(rentalRepository.findRentalById(rental.getId()).getDateReturned());
  }

  @Test
  public void testVerifyToolReady() {
    drill.setStatus(ToolStatus.AWAITING_INSPECTION);
    drill = toolRepository.save(drill);
    ToolVerificationRequestDto request =
        new ToolVerificationRequestDto(employee.getId(), ToolCondition.GOOD, true, null);

    ResponseEntity<ToolResponseDto> response =
        client.postForEntity("/tools/" + drill.getId() + "/verification", request, ToolResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(ToolStatus.IN_CIRCULATION, response.getBody().getStatus());
    assertEquals(ToolStatus.IN_CIRCULATION, toolRepository.findToolById(drill.getId()).getStatus());
    assertEquals(1, toolNoteRepository.findByToolId(drill.getId()).size());
  }

  @Test
  public void testVerifyToolReadyNotAwaitingInspection() {
    ToolVerificationRequestDto request =
        new ToolVerificationRequestDto(employee.getId(), ToolCondition.GOOD, true, null);

    ResponseEntity<ErrorResponseDto> response =
        client.postForEntity("/tools/" + drill.getId() + "/verification", request, ErrorResponseDto.class);

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(List.of("Tool " + drill.getId() + " is not awaiting inspection or repair (status: IN_CIRCULATION)"),
        response.getBody().getErrors());
    assertTrue(toolNoteRepository.findByToolId(drill.getId()).isEmpty());
  }

  @Test
  public void testGetToolNotes() {
    toolNoteRepository.save(new ToolNote(Date.valueOf("2026-10-04"), "Clean", ToolCondition.GOOD, drill, employee));

    ResponseEntity<ToolNoteResponseDto[]> response =
        client.getForEntity("/tools/" + drill.getId() + "/notes", ToolNoteResponseDto[].class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(1, response.getBody().length);
    assertEquals("Clean", response.getBody()[0].getContents());
    assertEquals(employee.getId(), response.getBody()[0].getAuthorId());
  }

  @Test
  public void testGetToolNotesToolNotFound() {
    ResponseEntity<ErrorResponseDto> response =
        client.getForEntity("/tools/" + UNKNOWN_ID + "/notes", ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Tool " + UNKNOWN_ID + " not found"), response.getBody().getErrors());
  }
}
