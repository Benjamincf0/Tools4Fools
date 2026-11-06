package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;

@ExtendWith(MockitoExtension.class)
public class ToolServiceTests {

  private static final int TOOL_ID = 1;
  private static final int TYPE_ID = 5;
  private static final int EMPLOYEE_ID = 7;
  private static final String USERNAME = "test-employee";
  private static final String SERIAL = "001DRILL";

  @Mock
  private ToolRepository toolRepo;
  @Mock
  private ToolNoteRepository toolNoteRepo;
  @Mock
  private ToolReservationRepository toolReservationRepo;
  @Mock
  private ToolTypeService toolTypeService;
  @Mock
  private EmployeeService employeeService;

  @InjectMocks
  private ToolService service;

  private ToolType toolType;
  private Tool tool;
  private Employee employee;

  @BeforeEach
  public void setUp() {
    toolType = new ToolType("Drill", 24.99, false);
    tool = new Tool(SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, toolType);
    tool.setId(TOOL_ID);
    employee = new Employee();
    employee.setId(EMPLOYEE_ID);
  }

  private void stubToolType() {
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(toolType);
  }

  private void stubEmployee() {
    when(employeeService.findEmployee(USERNAME)).thenReturn(employee);
  }

  private void assertNothingSaved() {
    verify(toolNoteRepo, never()).save(any());
    verify(toolRepo, never()).save(any());
  }

  @Test
  public void testCreateToolAwaitingInspection() {
    stubToolType();
    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.createTool(SERIAL, ToolStatus.AWAITING_INSPECTION, ToolCondition.GOOD, TYPE_ID));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals("A new tool cannot be awaiting inspection.", e.getMessage());
    verify(toolRepo, never()).save(any());
  }

  @Test
  public void testUpdateToolAwaitingInspectionToInCirculation() {
    assertCirculationBlockedFrom(ToolStatus.AWAITING_INSPECTION);
  }

  @Test
  public void testUpdateToolUnderRepairToInCirculation() {
    assertCirculationBlockedFrom(ToolStatus.UNDER_REPAIR);
  }

  @Test
  public void testUpdateToolKeepingStatus() {
    stubToolType();
    tool.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);

    Tool result = service.updateTool(TOOL_ID, SERIAL, ToolStatus.AWAITING_INSPECTION, ToolCondition.FAIR, TYPE_ID);

    assertEquals(ToolStatus.AWAITING_INSPECTION, result.getStatus());
    assertEquals(ToolCondition.FAIR, result.getCondition());
    verify(toolRepo).save(tool);
  }

  private void assertCirculationBlockedFrom(ToolStatus currentStatus) {
    stubToolType();
    tool.setStatus(currentStatus);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.updateTool(TOOL_ID, SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, TYPE_ID));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals("A tool must pass verification before returning to circulation.", e.getMessage());
    assertEquals(currentStatus, tool.getStatus());
    verify(toolRepo, never()).save(any());
  }

  @Test
  public void testGetToolNotes() {
    ToolNote note = new ToolNote(Date.valueOf("2026-10-04"), "Clean", ToolCondition.GOOD, tool, employee);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);
    when(toolNoteRepo.findByToolId(TOOL_ID)).thenReturn(List.of(note));

    assertEquals(List.of(note), service.getToolNotes(TOOL_ID, USERNAME));
  }

  @Test
  public void testGetToolNotesToolNotFound() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.getToolNotes(99, USERNAME));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    verify(toolNoteRepo, never()).findByToolId(99);
  }

  @Test
  public void testVerifyToolReadyPassed() {
    tool.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);
    stubEmployee();
    when(toolNoteRepo.save(any(ToolNote.class))).thenAnswer(returnsFirstArg());
    when(toolRepo.save(any(Tool.class))).thenAnswer(returnsFirstArg());

    Tool result = service.verifyToolReady(TOOL_ID,
        new ToolVerificationRequestDto(ToolCondition.GOOD, true, null), USERNAME);

    assertEquals(ToolStatus.IN_CIRCULATION, result.getStatus());
    assertEquals(ToolCondition.GOOD, result.getCondition());
    assertEquals(1, tool.numberOfNote());
    assertEquals(Date.valueOf(LocalDate.now()), tool.getNote(0).getDate());
    verify(toolNoteRepo).save(any(ToolNote.class));
    verify(toolRepo).save(tool);
  }

  @Test
  public void testVerifyToolReadyFailed() {
    tool.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);
    stubEmployee();
    when(toolNoteRepo.save(any(ToolNote.class))).thenAnswer(returnsFirstArg());
    when(toolRepo.save(any(Tool.class))).thenAnswer(returnsFirstArg());

    Tool result = service.verifyToolReady(TOOL_ID,
        new ToolVerificationRequestDto(ToolCondition.POOR, false, "Chuck wobbles"), USERNAME);

    assertEquals(ToolStatus.UNDER_REPAIR, result.getStatus());
    assertEquals("Chuck wobbles", tool.getNote(0).getContents());
  }

  @Test
  public void testVerifyToolReadyAfterRepair() {
    tool.setStatus(ToolStatus.UNDER_REPAIR);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);
    stubEmployee();
    when(toolNoteRepo.save(any(ToolNote.class))).thenAnswer(returnsFirstArg());
    when(toolRepo.save(any(Tool.class))).thenAnswer(returnsFirstArg());

    Tool result = service.verifyToolReady(TOOL_ID,
        new ToolVerificationRequestDto(ToolCondition.GOOD, true, "Repaired"), USERNAME);

    assertEquals(ToolStatus.IN_CIRCULATION, result.getStatus());
  }

  @Test
  public void testVerifyToolReadyNotAwaitingInspection() {
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);
    stubEmployee();

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.verifyToolReady(TOOL_ID,
        new ToolVerificationRequestDto(ToolCondition.GOOD, true, null), USERNAME));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Tool 1 is not awaiting inspection or repair (status: IN_CIRCULATION)"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testVerifyToolReadyFailedWithoutReason() {
    tool.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);
    stubEmployee();

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.verifyToolReady(TOOL_ID,
        new ToolVerificationRequestDto(ToolCondition.POOR, false, ""), USERNAME));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("A reason is required when a tool fails verification"), e.getErrors());
    assertEquals(ToolStatus.AWAITING_INSPECTION, tool.getStatus());
    assertNothingSaved();
  }

  @Test
  public void testVerifyToolReadyDamagedCannotPass() {
    tool.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);
    stubEmployee();

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.verifyToolReady(TOOL_ID,
        new ToolVerificationRequestDto(ToolCondition.DAMAGED, true, null), USERNAME));

    assertEquals(List.of("A damaged tool cannot be made available for rental"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testVerifyToolReadyMissingCondition() {
    tool.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);
    stubEmployee();

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.verifyToolReady(TOOL_ID,
        new ToolVerificationRequestDto(null, true, null), USERNAME));

    assertEquals(List.of("Condition is required"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testVerifyToolReadyNotAnEmployee() {
    tool.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(employeeService.findEmployee(USERNAME))
        .thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, "Only employees can perform this action"));

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.verifyToolReady(TOOL_ID,
        new ToolVerificationRequestDto(ToolCondition.GOOD, true, null), USERNAME));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    assertEquals(ToolStatus.AWAITING_INSPECTION, tool.getStatus());
    assertNothingSaved();
  }

  @Test
  public void testGetToolNotesNotAnEmployee() {
    when(employeeService.findEmployee(USERNAME))
        .thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, "Only employees can perform this action"));

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.getToolNotes(TOOL_ID, USERNAME));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    verify(toolNoteRepo, never()).findByToolId(TOOL_ID);
  }

  @Test
  public void testVerifyToolReadyToolNotFound() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.verifyToolReady(99,
        new ToolVerificationRequestDto(ToolCondition.GOOD, true, null), USERNAME));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertEquals(List.of("Tool not found."), e.getErrors());
    assertNothingSaved();
  }
}
