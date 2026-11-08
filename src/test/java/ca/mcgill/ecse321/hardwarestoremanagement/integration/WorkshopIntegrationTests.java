package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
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
import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRepository;

public class WorkshopIntegrationTests extends AuthenticatedIntegrationTest {

  private static final int UNKNOWN_ID = Integer.MAX_VALUE;
  private static final LocalDate START = LocalDate.now().plusDays(7);
  private static final LocalDate END = START.plusDays(2);
  private static final LocalTime FROM = LocalTime.of(10, 0);
  private static final LocalTime TO = LocalTime.of(12, 0);

  @Autowired
  private WorkshopRepository workshopRepo;
  @Autowired
  private ToolTypeRepository toolTypeRepo;

  private ToolType drillType;

  @BeforeEach
  public void setUp() {
    clearDatabase();
    drillType = toolTypeRepo.save(new ToolType("Drill", 24.99, true));
  }

  @AfterEach
  public void clearDatabase() {
    workshopRepo.deleteAll();
    toolTypeRepo.deleteAll();
  }

  /** Sends a request as the logged-in test employee. */
  private <T> ResponseEntity<T> send(HttpMethod method, String url, Object body, Class<T> responseType) {
    return client.exchange(url, method, new HttpEntity<>(body, authHeaders), responseType);
  }

  /** Sends a request as a logged-in manager, for the manager-only endpoints. */
  private <T> ResponseEntity<T> sendAsManager(HttpMethod method, String url, Object body, Class<T> responseType) {
    return client.exchange(url, method, new HttpEntity<>(body, logInAsManager()), responseType);
  }

  /** A 3-day workshop from 10:00 to 12:00 with the given capacity, taught by the test employee about drills. */
  private WorkshopRequestDto request(int capacity) {
    return new WorkshopRequestDto(START, END, FROM, TO, capacity, 49.99, employee.getId(), drillType.getId());
  }

  /** Saves a workshop directly through the persistence layer, taught by the test employee. */
  private Workshop existingWorkshop() {
    Workshop w = new Workshop(Date.valueOf(START), Date.valueOf(END), Time.valueOf(FROM), Time.valueOf(TO), 10,
        49.99, employee);
    w.setTeaches(drillType);
    return workshopRepo.save(w);
  }

  // POST /workshops

  @Test
  public void testCreateWorkshop() {
    ResponseEntity<WorkshopResponseDto> response =
        sendAsManager(HttpMethod.POST, "/workshops", request(10), WorkshopResponseDto.class);

    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    WorkshopResponseDto body = response.getBody();
    assertEquals(START, body.startDate());
    assertEquals(FROM, body.startTime());
    assertEquals(employee.getId(), body.instructorId());
    assertEquals(drillType.getId(), body.toolTypeId());
    assertNotNull(workshopRepo.findWorkshopById(body.id()));
  }

  @Test
  public void testCreateWorkshopNotManager() {
    ResponseEntity<ErrorResponseDto> response = send(HttpMethod.POST, "/workshops", request(10), ErrorResponseDto.class);

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(List.of("Only managers can perform this action"), response.getBody().getErrors());
    assertEquals(0, workshopRepo.count());
  }

  // GET /workshops and GET /workshops/{id}

  @Test
  public void testGetAllWorkshops() {
    existingWorkshop();

    ResponseEntity<WorkshopResponseDto[]> response =
        send(HttpMethod.GET, "/workshops", null, WorkshopResponseDto[].class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(1, response.getBody().length);
  }

  @Test
  public void testGetWorkshop() {
    int id = existingWorkshop().getId();

    ResponseEntity<WorkshopResponseDto> response =
        send(HttpMethod.GET, "/workshops/" + id, null, WorkshopResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(id, response.getBody().id());
  }

  @Test
  public void testGetWorkshopNotFound() {
    ResponseEntity<ErrorResponseDto> response =
        send(HttpMethod.GET, "/workshops/" + UNKNOWN_ID, null, ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Workshop not found."), response.getBody().getErrors());
  }

  // PUT /workshops/{id}

  @Test
  public void testUpdateWorkshop() {
    // Same slot, so it must not conflict with itself
    int id = existingWorkshop().getId();

    ResponseEntity<WorkshopResponseDto> response =
        sendAsManager(HttpMethod.PUT, "/workshops/" + id, request(25), WorkshopResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(25, workshopRepo.findWorkshopById(id).getCapacity());
  }

  @Test
  public void testUpdateWorkshopInvalidCapacity() {
    int id = existingWorkshop().getId();

    ResponseEntity<ErrorResponseDto> response =
        sendAsManager(HttpMethod.PUT, "/workshops/" + id, request(0), ErrorResponseDto.class);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Capacity must be positive."), response.getBody().getErrors());
    assertEquals(10, workshopRepo.findWorkshopById(id).getCapacity());
  }

  // DELETE /workshops/{id}

  @Test
  public void testDeleteWorkshop() {
    int id = existingWorkshop().getId();

    ResponseEntity<Void> response = sendAsManager(HttpMethod.DELETE, "/workshops/" + id, null, Void.class);

    assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    assertNull(workshopRepo.findWorkshopById(id));
  }

  @Test
  public void testDeleteWorkshopNotFound() {
    ResponseEntity<ErrorResponseDto> response =
        sendAsManager(HttpMethod.DELETE, "/workshops/" + UNKNOWN_ID, null, ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
  }
}
