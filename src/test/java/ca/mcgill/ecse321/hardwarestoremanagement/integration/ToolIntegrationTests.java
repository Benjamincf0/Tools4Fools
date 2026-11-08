package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;

public class ToolIntegrationTests extends AuthenticatedIntegrationTest {

  private static final int UNKNOWN_ID = Integer.MAX_VALUE;

  @Autowired
  private ToolTypeRepository toolTypeRepository;
  @Autowired
  private ToolRepository toolRepository;
  @Autowired
  private ToolNoteRepository toolNoteRepository;

  private Tool drill;

  @BeforeEach
  public void setUp() {
    clearDatabase();
    ToolType toolType = toolTypeRepository.save(new ToolType("Drill", 24.99, false));
    drill = toolRepository.save(new Tool("001DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, toolType));
  }

  @AfterEach
  public void clearDatabase() {
    toolNoteRepository.deleteAll();
    toolRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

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
}
