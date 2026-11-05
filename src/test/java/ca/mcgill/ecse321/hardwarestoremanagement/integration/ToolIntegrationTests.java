package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Date;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EmployeeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public class ToolIntegrationTests {

  @Autowired
  private TestRestTemplate client;

  @Autowired
  private ToolRepository toolRepo;

  @Autowired
  private ToolTypeRepository toolTypeRepo;

  @Autowired
  private ToolNoteRepository toolNoteRepo;

  @Autowired
  private EmployeeRepository employeeRepo;

  private static final int MISSING_ID = -1;

  private ToolType drill;

  @BeforeEach
  public void setUp() {
    clearDatabase();
    drill = toolTypeRepo.save(new ToolType("Drill", 20.0, false));
  }

  @AfterEach
  public void clearDatabase() {
    toolNoteRepo.deleteAll();
    toolRepo.deleteAll();
    employeeRepo.deleteAll();
    toolTypeRepo.deleteAll();
  }

  /** Saves an in-circulation drill directly through the persistence layer. */
  private Tool existingTool(String serialNumber) {
    return toolRepo.save(new Tool(serialNumber, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, drill));
  }

  // POST /tools

  @Test
  public void testCreateTool() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(drill.getId(), "DRILL-001", ToolStatus.IN_CIRCULATION,
        ToolCondition.NEW);

    // Act
    ResponseEntity<ToolResponseDto> response = client.postForEntity("/tools", request, ToolResponseDto.class);

    // Assert
    assertEquals(HttpStatus.CREATED, response.getStatusCode());
    ToolResponseDto body = response.getBody();
    assertNotNull(body);
    assertTrue(body.id() > 0);
    assertEquals(drill.getId(), body.typeId());
    assertEquals("DRILL-001", body.serialNumber());
    assertEquals(ToolStatus.IN_CIRCULATION, body.status());
    assertEquals(ToolCondition.NEW, body.condition());
    assertNotNull(toolRepo.findToolById(body.id()));
  }

  @Test
  public void testCreateToolMissingStatus() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(drill.getId(), "DRILL-001", null, ToolCondition.NEW);

    // Act
    ResponseEntity<String> response = client.postForEntity("/tools", request, String.class);

    // Assert
    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals("A tool must have a serial number, status, and condition.", response.getBody());
  }

  @Test
  public void testCreateToolUnknownToolType() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(MISSING_ID, "DRILL-001", ToolStatus.IN_CIRCULATION,
        ToolCondition.NEW);

    // Act
    ResponseEntity<String> response = client.postForEntity("/tools", request, String.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals("Tool type " + MISSING_ID + " not found.", response.getBody());
  }

  @Test
  public void testCreateToolDuplicateSerialNumber() {
    // Arrange
    existingTool("DRILL-001");
    ToolRequestDto request = new ToolRequestDto(drill.getId(), "DRILL-001", ToolStatus.IN_CIRCULATION,
        ToolCondition.NEW);

    // Act
    ResponseEntity<String> response = client.postForEntity("/tools", request, String.class);

    // Assert
    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals("A tool already exists with the same serial number.", response.getBody());
  }

  // GET /tools

  @Test
  public void testGetAllTools() {
    // Arrange
    existingTool("DRILL-001");
    existingTool("DRILL-002");

    // Act
    ResponseEntity<ToolResponseDto[]> response = client.getForEntity("/tools", ToolResponseDto[].class);

    // Assert
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(2, response.getBody().length);
  }

  // GET /tools/{id}

  @Test
  public void testGetTool() {
    // Arrange
    Tool tool = existingTool("DRILL-001");

    // Act
    ResponseEntity<ToolResponseDto> response =
        client.getForEntity("/tools/" + tool.getId(), ToolResponseDto.class);

    // Assert
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(tool.getId(), response.getBody().id());
    assertEquals("DRILL-001", response.getBody().serialNumber());
  }

  @Test
  public void testGetToolNotFound() {
    // Act
    ResponseEntity<String> response = client.getForEntity("/tools/" + MISSING_ID, String.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals("Tool not found.", response.getBody());
  }

  // PUT /tools/{id}

  @Test
  public void testUpdateTool() {
    // Arrange
    Tool tool = existingTool("DRILL-001");
    ToolRequestDto request = new ToolRequestDto(drill.getId(), "DRILL-001", ToolStatus.UNDER_REPAIR,
        ToolCondition.DAMAGED);

    // Act
    ResponseEntity<ToolResponseDto> response = client.exchange("/tools/" + tool.getId(), HttpMethod.PUT,
        new HttpEntity<>(request), ToolResponseDto.class);

    // Assert
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(ToolStatus.UNDER_REPAIR, response.getBody().status());
    Tool saved = toolRepo.findToolById(tool.getId());
    assertEquals(ToolStatus.UNDER_REPAIR, saved.getStatus());
    assertEquals(ToolCondition.DAMAGED, saved.getCondition());
  }

  @Test
  public void testUpdateToolNotFound() {
    // Arrange
    ToolRequestDto request = new ToolRequestDto(drill.getId(), "DRILL-001", ToolStatus.IN_CIRCULATION,
        ToolCondition.NEW);

    // Act
    ResponseEntity<String> response = client.exchange("/tools/" + MISSING_ID, HttpMethod.PUT,
        new HttpEntity<>(request), String.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals("Tool not found.", response.getBody());
  }

  @Test
  public void testUpdateToolDuplicateSerialNumber() {
    // Arrange
    Tool tool = existingTool("DRILL-001");
    existingTool("DRILL-002");
    ToolRequestDto request = new ToolRequestDto(drill.getId(), "DRILL-002", ToolStatus.IN_CIRCULATION,
        ToolCondition.NEW);

    // Act
    ResponseEntity<String> response = client.exchange("/tools/" + tool.getId(), HttpMethod.PUT,
        new HttpEntity<>(request), String.class);

    // Assert
    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals("DRILL-001", toolRepo.findToolById(tool.getId()).getSerialNumber());
  }

  // DELETE /tools/{id}

  @Test
  public void testRemoveToolWithoutHistoryDeletesIt() {
    // Arrange
    Tool tool = existingTool("DRILL-001");

    // Act
    ResponseEntity<Void> response = client.exchange("/tools/" + tool.getId(), HttpMethod.DELETE, null, Void.class);

    // Assert
    assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    assertNull(toolRepo.findToolById(tool.getId()));
  }

  @Test
  public void testRemoveToolWithNotesMarksItRemoved() {
    // Arrange
    Tool tool = existingTool("DRILL-001");
    Employee employee = employeeRepo.save(new Employee());
    toolNoteRepo.save(new ToolNote(Date.valueOf("2026-11-01"), "Returned in good shape", ToolCondition.GOOD,
        tool, employee));

    // Act
    ResponseEntity<Void> response = client.exchange("/tools/" + tool.getId(), HttpMethod.DELETE, null, Void.class);

    // Assert
    assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    Tool saved = toolRepo.findToolById(tool.getId());
    assertNotNull(saved);
    assertEquals(ToolStatus.REMOVED, saved.getStatus());
  }

  @Test
  public void testRemoveToolNotFound() {
    // Act
    ResponseEntity<String> response = client.exchange("/tools/" + MISSING_ID, HttpMethod.DELETE, null, String.class);

    // Assert
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals("Tool not found.", response.getBody());
  }
}
