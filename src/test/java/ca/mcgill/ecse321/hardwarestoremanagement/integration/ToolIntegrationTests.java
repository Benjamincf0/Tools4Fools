package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ErrorResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolNoteResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;

import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.RentalRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;

public class ToolIntegrationTests extends AuthenticatedIntegrationTest {

  private static final int UNKNOWN_ID = Integer.MAX_VALUE;

  @Autowired
  private ToolTypeRepository toolTypeRepository;
  @Autowired
  private ToolRepository toolRepository;
  @Autowired
  private ToolNoteRepository toolNoteRepository;

  @Autowired
  private RentalRepository rentalRepository;
  @Autowired
  private ToolReservationRepository toolReservationRepository;

  private ToolType drillType;
  private Tool drill;

  @BeforeEach
  public void setUp() {
    clearDatabase();

    drillType = toolTypeRepository.save(new ToolType("Drill", 24.99, false));
    drill = toolRepository.save(new Tool("001DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, drillType));
  }

  @AfterEach
  public void clearDatabase() {
    toolNoteRepository.deleteAll();
    toolReservationRepository.deleteAll();
    rentalRepository.deleteAll();
    toolRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  /** Sends a request as the logged-in test employee. */
  private <T> ResponseEntity<T> send(HttpMethod method, String url, Object body, Class<T> responseType) {
    return client.exchange(url, method, new HttpEntity<>(body, authHeaders), responseType);
  }

  /** Sends a request as a logged-in manager, for the manager-only endpoints. */
  private <T> ResponseEntity<T> sendAsManager(HttpMethod method, String url, Object body, Class<T> responseType) {
    return client.exchange(url, method, new HttpEntity<>(body, logInAsManager()), responseType);
  }

  // POST /tools

  @Test
  public void testCreateTool() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(drillType.getId(), "002DRILL", ToolStatus.IN_CIRCULATION,
        ToolCondition.NEW);

    // Act
    ResponseEntity<ToolResponseDto> response = sendAsManager(HttpMethod.POST, "/tools", request, ToolResponseDto.class);

    // Assert
    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    ToolResponseDto body = response.getBody();
    assertNotNull(body);
    assertTrue(body.id() > 0);
    assertEquals(drillType.getId(), body.typeId());
    assertEquals("002DRILL", body.serialNumber());
    assertEquals(ToolStatus.IN_CIRCULATION, body.status());
    assertEquals(ToolCondition.NEW, body.condition());
    assertNotNull(toolRepository.findToolById(body.id()));
  }

  @Test
  public void testCreateToolMissingStatus() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(drillType.getId(), "002DRILL", null, ToolCondition.NEW);

    // Act
    ResponseEntity<ErrorResponseDto> response = sendAsManager(HttpMethod.POST, "/tools", request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("A tool must have a serial number, status, and condition."), response.getBody().getErrors());
  }

  @Test
  public void testCreateToolUnknownToolType() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(UNKNOWN_ID, "002DRILL", ToolStatus.IN_CIRCULATION,
        ToolCondition.NEW);

    // Act
    ResponseEntity<ErrorResponseDto> response = sendAsManager(HttpMethod.POST, "/tools", request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Tool type " + UNKNOWN_ID + " not found."), response.getBody().getErrors());
  }

  @Test
  public void testCreateToolDuplicateSerialNumber() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(drillType.getId(), drill.getSerialNumber(),
        ToolStatus.IN_CIRCULATION, ToolCondition.NEW);

    // Act
    ResponseEntity<ErrorResponseDto> response = sendAsManager(HttpMethod.POST, "/tools", request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(List.of("A tool already exists with the same serial number."), response.getBody().getErrors());
  }

  // GET /tools

  @Test
  public void testGetAllToolsNotLoggedIn() {
    // Act: no session cookie is sent
    ResponseEntity<String> response = client.getForEntity("/tools", String.class);

    // Assert
    assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
  }

  @Test
  public void testGetAllTools() {
    // Arrange
    toolRepository.save(new Tool("002DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.NEW, drillType));

    // Act
    ResponseEntity<ToolResponseDto[]> response = send(HttpMethod.GET, "/tools", null, ToolResponseDto[].class);

    // Assert
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(2, response.getBody().length);
  }

  // GET /tools/{id}

  @Test
  public void testGetTool() {
    // Act
    ResponseEntity<ToolResponseDto> response =
        send(HttpMethod.GET, "/tools/" + drill.getId(), null, ToolResponseDto.class);

    // Assert
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(drill.getId(), response.getBody().id());
    assertEquals("001DRILL", response.getBody().serialNumber());
    assertEquals(ToolStatus.IN_CIRCULATION, response.getBody().status());
    assertEquals(ToolCondition.GOOD, response.getBody().condition());
  }

  @Test
  public void testGetToolNotFound() {
    // Act
    ResponseEntity<ErrorResponseDto> response =
        send(HttpMethod.GET, "/tools/" + UNKNOWN_ID, null, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Tool not found."), response.getBody().getErrors());
  }

  // PUT /tools/{id}

  @Test
  public void testUpdateTool() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(drillType.getId(), "001DRILL", ToolStatus.UNDER_REPAIR,
        ToolCondition.DAMAGED);

    // Act
    ResponseEntity<ToolResponseDto> response =
        sendAsManager(HttpMethod.PUT, "/tools/" + drill.getId(), request, ToolResponseDto.class);

    // Assert
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(ToolStatus.UNDER_REPAIR, response.getBody().status());
    Tool saved = toolRepository.findToolById(drill.getId());
    assertEquals(ToolStatus.UNDER_REPAIR, saved.getStatus());
    assertEquals(ToolCondition.DAMAGED, saved.getCondition());
  }

  @Test
  public void testUpdateToolNotFound() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(drillType.getId(), "001DRILL", ToolStatus.IN_CIRCULATION,
        ToolCondition.NEW);

    // Act
    ResponseEntity<ErrorResponseDto> response =
        sendAsManager(HttpMethod.PUT, "/tools/" + UNKNOWN_ID, request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Tool not found."), response.getBody().getErrors());
  }

  @Test
  public void testUpdateToolDuplicateSerialNumber() {
    // Arrange
    toolRepository.save(new Tool("002DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.NEW, drillType));
    ToolRequestDto request = new ToolRequestDto(drillType.getId(), "002DRILL", ToolStatus.IN_CIRCULATION,
        ToolCondition.NEW);

    // Act
    ResponseEntity<ErrorResponseDto> response =
        sendAsManager(HttpMethod.PUT, "/tools/" + drill.getId(), request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals("001DRILL", toolRepository.findToolById(drill.getId()).getSerialNumber());
  }

  // DELETE /tools/{id}

  @Test
  public void testRemoveToolWithoutHistoryDeletesIt() {
    // Act
    ResponseEntity<Void> response = sendAsManager(HttpMethod.DELETE, "/tools/" + drill.getId(), null, Void.class);

    // Assert
    assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    assertNull(toolRepository.findToolById(drill.getId()));
  }

  @Test
  public void testRemoveToolWithNotesMarksItRemoved() {
    // Arrange
    toolNoteRepository.save(new ToolNote(Date.valueOf("2026-11-01"), "Returned in good shape", ToolCondition.GOOD,
        drill, employee));

    // Act
    ResponseEntity<Void> response = sendAsManager(HttpMethod.DELETE, "/tools/" + drill.getId(), null, Void.class);

    // Assert
    assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    Tool saved = toolRepository.findToolById(drill.getId());
    assertNotNull(saved);
    assertEquals(ToolStatus.REMOVED, saved.getStatus());
  }

  @Test
  public void testRemoveToolNotFound() {
    // Act
    ResponseEntity<ErrorResponseDto> response =
        sendAsManager(HttpMethod.DELETE, "/tools/" + UNKNOWN_ID, null, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Tool not found."), response.getBody().getErrors());
  }

  // POST /tools/{id}/verification and GET /tools/{id}/notes

  @Test
  public void testVerifyToolReady() {
    drill.setStatus(ToolStatus.AWAITING_INSPECTION);
    drill = toolRepository.save(drill);
    ToolVerificationRequestDto request =
        new ToolVerificationRequestDto(ToolCondition.GOOD, true, null);

    ResponseEntity<ToolResponseDto> response =
        client.postForEntity("/tools/" + drill.getId() + "/verification", new HttpEntity<>(request, authHeaders), ToolResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(ToolStatus.IN_CIRCULATION, response.getBody().status());
    assertEquals(ToolStatus.IN_CIRCULATION, toolRepository.findToolById(drill.getId()).getStatus());
    List<ToolNote> notes = toolNoteRepository.findByToolId(drill.getId());
    assertEquals(1, notes.size());
    assertEquals(employee.getId(), notes.get(0).getAuthor().getId());
  }

  @Test
  public void testVerifyToolReadyNotAwaitingInspection() {
    ToolVerificationRequestDto request =
        new ToolVerificationRequestDto(ToolCondition.GOOD, true, null);

    ResponseEntity<ErrorResponseDto> response =
        client.postForEntity("/tools/" + drill.getId() + "/verification", new HttpEntity<>(request, authHeaders), ErrorResponseDto.class);

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals(List.of("Tool " + drill.getId() + " is not awaiting inspection or repair (status: IN_CIRCULATION)"),
        response.getBody().getErrors());
    assertTrue(toolNoteRepository.findByToolId(drill.getId()).isEmpty());
  }

  @Test
  public void testGetToolNotes() {
    toolNoteRepository.save(new ToolNote(Date.valueOf("2026-10-04"), "Clean", ToolCondition.GOOD, drill, employee));

    ResponseEntity<ToolNoteResponseDto[]> response =
        client.exchange("/tools/" + drill.getId() + "/notes", HttpMethod.GET, new HttpEntity<>(authHeaders), ToolNoteResponseDto[].class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(1, response.getBody().length);
    assertEquals("Clean", response.getBody()[0].getContents());
    assertEquals(employee.getId(), response.getBody()[0].getAuthorId());
  }

  @Test
  public void testGetToolNotesNewestFirstWithAuthorUsername() {
    toolNoteRepository.save(new ToolNote(Date.valueOf("2026-10-01"), "Checked out", ToolCondition.GOOD, drill, employee));
    toolNoteRepository.save(new ToolNote(Date.valueOf("2026-10-04"), "Returned", ToolCondition.FAIR, drill, employee));

    ResponseEntity<ToolNoteResponseDto[]> response =
        send(HttpMethod.GET, "/tools/" + drill.getId() + "/notes", null, ToolNoteResponseDto[].class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(List.of("Returned", "Checked out"),
        List.of(response.getBody()).stream().map(ToolNoteResponseDto::getContents).toList());
    assertEquals("test-employee", response.getBody()[0].getAuthorUsername());
  }

  // GET /tools?status=

  private List<String> serialsWithStatus(String query) {
    ResponseEntity<ToolResponseDto[]> response = send(HttpMethod.GET, "/tools" + query, null, ToolResponseDto[].class);
    assertEquals(HttpStatus.OK, response.getStatusCode());
    return List.of(response.getBody()).stream().map(ToolResponseDto::serialNumber).toList();
  }

  private void saveInspectionTools() {
    toolRepository.save(new Tool("002WAIT", ToolStatus.AWAITING_INSPECTION, ToolCondition.GOOD, drillType));
    toolRepository.save(new Tool("003REPAIR", ToolStatus.UNDER_REPAIR, ToolCondition.DAMAGED, drillType));
  }

  @Test
  public void testGetToolsByStatus() {
    saveInspectionTools();

    assertEquals(List.of("002WAIT"), serialsWithStatus("?status=AWAITING_INSPECTION"));
    assertEquals(List.of("002WAIT", "003REPAIR"),
        serialsWithStatus("?status=AWAITING_INSPECTION&status=UNDER_REPAIR"));
  }

  @Test
  public void testGetToolsWithoutStatusReturnsAll() {
    saveInspectionTools();

    assertEquals(3, serialsWithStatus("").size());
  }

  @Test
  public void testGetToolsInvalidStatus() {
    ResponseEntity<ErrorResponseDto> response = send(HttpMethod.GET, "/tools?status=abc", null, ErrorResponseDto.class);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Invalid value for status"), response.getBody().getErrors());
  }

  @Test
  public void testGetToolNotesToolNotFound() {
    ResponseEntity<ErrorResponseDto> response =
        client.exchange("/tools/" + UNKNOWN_ID + "/notes", HttpMethod.GET, new HttpEntity<>(authHeaders), ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Tool not found."), response.getBody().getErrors());
  }

  @Test
  public void testVerifyToolReadyNotAnEmployee() {
    drill.setStatus(ToolStatus.AWAITING_INSPECTION);
    drill = toolRepository.save(drill);
    ToolVerificationRequestDto request = new ToolVerificationRequestDto(ToolCondition.GOOD, true, null);

    ResponseEntity<ErrorResponseDto> response = client.postForEntity("/tools/" + drill.getId() + "/verification",
        new HttpEntity<>(request, logInWithoutEmployeeRole()), ErrorResponseDto.class);

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(List.of("Only employees can perform this action"), response.getBody().getErrors());
    assertEquals(ToolStatus.AWAITING_INSPECTION, toolRepository.findToolById(drill.getId()).getStatus());
    assertTrue(toolNoteRepository.findByToolId(drill.getId()).isEmpty());
  }

  @Test
  public void testGetToolNotesNotAnEmployee() {
    ResponseEntity<ErrorResponseDto> response = client.exchange("/tools/" + drill.getId() + "/notes", HttpMethod.GET,
        new HttpEntity<>(logInWithoutEmployeeRole()), ErrorResponseDto.class);

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(List.of("Only employees can perform this action"), response.getBody().getErrors());
  }

  // Manager-only writes: the logged-in test employee is not a manager

  @Test
  public void testCreateToolNotManager() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(drillType.getId(), "002DRILL", ToolStatus.IN_CIRCULATION,
        ToolCondition.NEW);

    // Act
    ResponseEntity<ErrorResponseDto> response = send(HttpMethod.POST, "/tools", request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(List.of("Only managers can perform this action"), response.getBody().getErrors());
    assertEquals(1, toolRepository.count());
  }

  @Test
  public void testUpdateToolNotManager() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(drillType.getId(), "001DRILL", ToolStatus.UNDER_REPAIR,
        ToolCondition.DAMAGED);

    // Act
    ResponseEntity<ErrorResponseDto> response =
        send(HttpMethod.PUT, "/tools/" + drill.getId(), request, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(ToolStatus.IN_CIRCULATION, toolRepository.findToolById(drill.getId()).getStatus());
  }

  @Test
  public void testRemoveToolNotManager() {
    // Act
    ResponseEntity<ErrorResponseDto> response =
        send(HttpMethod.DELETE, "/tools/" + drill.getId(), null, ErrorResponseDto.class);

    // Assert
    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertNotNull(toolRepository.findToolById(drill.getId()));
  }

  @Test
  public void testIsAvailableTrue() {
    // Arrange
    List<Rental> rentals = List.of(
      rentalRepository.save(new Rental(Date.valueOf("2000-01-01"), Date.valueOf("2000-01-03"), null, null)),
      rentalRepository.save(new Rental(Date.valueOf("2000-01-10"), Date.valueOf("2000-02-01"), null, null)),
      rentalRepository.save(new Rental(Date.valueOf("2000-02-02"), Date.valueOf("2000-02-03"), null, null)),
      rentalRepository.save(new Rental(Date.valueOf("2000-02-15"), Date.valueOf("2000-02-24"), null, null))
    );

    for (Rental rental : rentals) {
      toolReservationRepository.save(new ToolReservation(drill, rental));
    }
    // Act
    ResponseEntity<Boolean> response1 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-01-04&endDate=2000-01-04",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response2 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-02-04&endDate=2000-02-14",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response3 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-02-25&endDate=2000-03-01",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response4 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=1999-12-01&endDate=1999-12-31",
      null,
      Boolean.class
    );

    // Assert
    assertEquals(HttpStatus.OK, response1.getStatusCode());
    assertEquals(Boolean.TRUE, response1.getBody());
    assertEquals(HttpStatus.OK, response2.getStatusCode());
    assertEquals(Boolean.TRUE, response2.getBody());
    assertEquals(HttpStatus.OK, response3.getStatusCode());
    assertEquals(Boolean.TRUE, response3.getBody());
    assertEquals(HttpStatus.OK, response4.getStatusCode());
    assertEquals(Boolean.TRUE, response4.getBody());
  }


  @Test
  public void testIsAvailableFalse() {
    // Arrange
    List<Rental> rentals = List.of(
      rentalRepository.save(new Rental(Date.valueOf("2000-01-01"), Date.valueOf("2000-01-03"), null, null)),
      rentalRepository.save(new Rental(Date.valueOf("2000-01-10"), Date.valueOf("2000-02-01"), null, null)),
      rentalRepository.save(new Rental(Date.valueOf("2000-02-02"), Date.valueOf("2000-02-03"), null, null)),
      rentalRepository.save(new Rental(Date.valueOf("2000-02-15"), Date.valueOf("2000-02-24"), null, null))
    );

    for (Rental rental : rentals) {
      toolReservationRepository.save(new ToolReservation(drill, rental));
    }

    // Act
    ResponseEntity<Boolean> response1 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-01-02&endDate=2000-01-02",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response2 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-01-11&endDate=2000-01-12",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response3 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-01-05&endDate=2000-01-11",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response4 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-02-20&endDate=2000-03-05",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response5 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-02-14&endDate=2000-02-25",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response6 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-01-03&endDate=2000-01-05",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response7 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=1999-12-30&endDate=2000-01-01",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response8 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-02-01&endDate=2000-02-02",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response9 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-01-02&endDate=2000-01-11",
      null,
      Boolean.class
    );
    ResponseEntity<Boolean> response10 = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-01-01&endDate=2000-03-01",
      null,
      Boolean.class
    );

    // Assert
    assertEquals(HttpStatus.OK, response1.getStatusCode());
    assertEquals(Boolean.FALSE, response1.getBody());
    assertEquals(HttpStatus.OK, response2.getStatusCode());
    assertEquals(Boolean.FALSE, response2.getBody());
    assertEquals(HttpStatus.OK, response3.getStatusCode());
    assertEquals(Boolean.FALSE, response3.getBody());
    assertEquals(HttpStatus.OK, response4.getStatusCode());
    assertEquals(Boolean.FALSE, response4.getBody());
    assertEquals(HttpStatus.OK, response5.getStatusCode());
    assertEquals(Boolean.FALSE, response5.getBody());
    assertEquals(HttpStatus.OK, response6.getStatusCode());
    assertEquals(Boolean.FALSE, response6.getBody());
    assertEquals(HttpStatus.OK, response7.getStatusCode());
    assertEquals(Boolean.FALSE, response7.getBody());
    assertEquals(HttpStatus.OK, response8.getStatusCode());
    assertEquals(Boolean.FALSE, response8.getBody());
    assertEquals(HttpStatus.OK, response9.getStatusCode());
    assertEquals(Boolean.FALSE, response9.getBody());
    assertEquals(HttpStatus.OK, response10.getStatusCode());
    assertEquals(Boolean.FALSE, response10.getBody());
  }

  @Test
  public void testIsAvailableToolNotInCirculation() {
    // Arrange
    drill.setStatus(ToolStatus.UNDER_REPAIR);
    drill = toolRepository.save(drill);

    // Act
    ResponseEntity<Boolean> response = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-01-04&endDate=2000-01-09",
      null,
      Boolean.class
    );

    // Assert
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(Boolean.FALSE, response.getBody());
  }

  @Test
  public void testIsAvailableBadTool() {
    // Act
    ResponseEntity<ErrorResponseDto> response = send(
      HttpMethod.GET,
      "/tools/" + UNKNOWN_ID + "/availability?startDate=2000-01-04&endDate=2000-01-09",
      null,
      ErrorResponseDto.class
    );

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(List.of("Tool not found."), response.getBody().getErrors());
  }


  @Test
  public void testIsAvailableBadDate() {
    // Act
    ResponseEntity<ErrorResponseDto> response = send(
      HttpMethod.GET,
      "/tools/" + drill.getId() + "/availability?startDate=2000-01-10&endDate=2000-01-09",
      null,
      ErrorResponseDto.class
    );

    // Assert
    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(
      List.of("End date cannot preceed start date."),
      response.getBody().getErrors()
    );
  }
}
