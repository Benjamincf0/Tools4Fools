package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ErrorResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolNoteResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EmployeeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public class ToolIntegrationTests {

  private static final int UNKNOWN_ID = Integer.MAX_VALUE;
  private static final String USERNAME = "test-employee";
  private static final String PASSWORD = "test-password";

  @Autowired
  private TestRestTemplate client;

  @Autowired
  private ToolTypeRepository toolTypeRepository;
  @Autowired
  private ToolRepository toolRepository;
  @Autowired
  private ToolNoteRepository toolNoteRepository;
  @Autowired
  private EmployeeRepository employeeRepository;
  @Autowired
  private AccountRepository accountRepository;
  @Autowired
  private PasswordEncoder passwordEncoder;

  private Tool drill;
  private Employee employee;
  private HttpHeaders authHeaders;

  @BeforeEach
  public void setUp() {
    clearDatabase();
    ToolType toolType = toolTypeRepository.save(new ToolType("Drill", 24.99, false));
    drill = toolRepository.save(new Tool("001DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, toolType));
    employee = employeeRepository.save(new Employee());
    accountRepository.save(new Account(USERNAME, passwordEncoder.encode(PASSWORD), "employee@test.com"));
    authHeaders = new LoginTestDriver(client).login(USERNAME, PASSWORD).headers();
  }

  @AfterEach
  public void clearDatabase() {
    accountRepository.deleteAll();
    toolNoteRepository.deleteAll();
    toolRepository.deleteAll();
    employeeRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  @Test
  public void testVerifyToolReady() {
    drill.setStatus(ToolStatus.AWAITING_INSPECTION);
    drill = toolRepository.save(drill);
    ToolVerificationRequestDto request =
        new ToolVerificationRequestDto(employee.getId(), ToolCondition.GOOD, true, null);

    ResponseEntity<ToolResponseDto> response =
        client.postForEntity("/tools/" + drill.getId() + "/verification", new HttpEntity<>(request, authHeaders), ToolResponseDto.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(ToolStatus.IN_CIRCULATION, response.getBody().status());
    assertEquals(ToolStatus.IN_CIRCULATION, toolRepository.findToolById(drill.getId()).getStatus());
    assertEquals(1, toolNoteRepository.findByToolId(drill.getId()).size());
  }

  @Test
  public void testVerifyToolReadyNotAwaitingInspection() {
    ToolVerificationRequestDto request =
        new ToolVerificationRequestDto(employee.getId(), ToolCondition.GOOD, true, null);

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
  public void testGetToolNotesToolNotFound() {
    ResponseEntity<ErrorResponseDto> response =
        client.exchange("/tools/" + UNKNOWN_ID + "/notes", HttpMethod.GET, new HttpEntity<>(authHeaders), ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertEquals(List.of("Tool not found."), response.getBody().getErrors());
  }
}
