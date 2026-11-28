package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import ca.mcgill.ecse321.hardwarestoremanagement.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolNoteResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.RentalRepository;

@ExtendWith(MockitoExtension.class)
public class ToolServiceTests {

  @Mock
  private ToolRepository toolRepo;

  @Mock
  private ToolNoteRepository toolNoteRepo;

  @Mock
  private ToolReservationRepository toolReservationRepo;

  @Mock
  private RentalRepository rentalRepo;

  @Mock
  private ToolTypeService toolTypeService;

  @Mock
  private EmployeeService employeeService;

  @Mock
  private ManagerService managerService;

  @Mock
  private AccountRepository accountRepo;

  @InjectMocks
  private ToolService service;

  private static final int TOOL_ID = 1;
  private static final int TYPE_ID = 10;
  private static final String SERIAL = "DRILL-001";
  private static final int EMPLOYEE_ID = 7;
  private static final String USERNAME = "test-employee";
  private static final String MANAGER = "test-manager";
  private static final String NOT_MANAGER = "Only managers can perform this action";

  /** Creates a tool type with the given ID, as if it had been loaded from the database. */
  private static ToolType savedToolType(int id, String name) {
    ToolType t = new ToolType(name, 20.0, false);
    t.setId(id);
    return t;
  }

  /** Creates an in-circulation tool with the given ID, as if it had been loaded from the database. */
  private static Tool savedTool(int id, String serialNumber, ToolType type) {
    Tool t = new Tool(serialNumber, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, type);
    t.setId(id);
    return t;
  }

  private static Rental savedRental(Date startDate, Date endDate) {
    Rental r = new Rental();
    r.setStartDate(startDate);
    r.setEndDate(endDate);
    return r;
  }

  /** Asserts that the action throws a HardwareStoreException with the given status and message. */
  private static void assertFailsWith(HttpStatus status, String message, Executable action) {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, action);
    assertEquals(status, e.getStatus());
    assertEquals(message, e.getMessage());
  }

  // getAllTools and getToolById

  @Test
  public void testGetAllTools() {
    // Arrange
    ToolType drill = savedToolType(TYPE_ID, "Drill");
    Tool first = savedTool(1, "DRILL-001", drill);
    Tool second = savedTool(2, "DRILL-002", drill);
    when(toolRepo.findAll()).thenReturn(List.of(first, second));

    // Act
    List<Tool> all = service.getAllTools();

    // Assert
    assertEquals(List.of(first, second), all);
  }

  @Test
  public void testGetToolsWithoutStatusReturnsAll() {
    Tool first = savedTool(1, "DRILL-001", savedToolType(TYPE_ID, "Drill"));
    when(toolRepo.findAll()).thenReturn(List.of(first));

    assertEquals(List.of(first), service.getTools(null));
    assertEquals(List.of(first), service.getTools(List.of()));
    verify(toolRepo, never()).findByStatusInOrderByIdAsc(any());
  }

  @Test
  public void testGetToolsByStatus() {
    Tool waiting = savedTool(1, "DRILL-001", savedToolType(TYPE_ID, "Drill"));
    waiting.setStatus(ToolStatus.AWAITING_INSPECTION);
    List<ToolStatus> statuses = List.of(ToolStatus.AWAITING_INSPECTION, ToolStatus.UNDER_REPAIR);
    when(toolRepo.findByStatusInOrderByIdAsc(statuses)).thenReturn(List.of(waiting));

    assertEquals(List.of(waiting), service.getTools(statuses));
    verify(toolRepo, never()).findAll();
  }

  @Test
  public void testGetToolByIdSuccess() {
    // Arrange
    Tool existing = savedTool(TOOL_ID, SERIAL, savedToolType(TYPE_ID, "Drill"));
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(existing);

    // Act and Assert
    assertSame(existing, service.getToolById(TOOL_ID));
  }

  @Test
  public void testGetToolByIdNotFound() {
    // Arrange
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(null);

    // Act and Assert
    assertFailsWith(HttpStatus.NOT_FOUND, "Tool not found.", () -> service.getToolById(TOOL_ID));
  }

  // createTool

  @Test
  public void testCreateToolSuccess() {
    // Arrange
    ToolType drill = savedToolType(TYPE_ID, "Drill");
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(drill);

    // Act
    Tool created = service.createTool(SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID, MANAGER);

    // Assert
    assertEquals(SERIAL, created.getSerialNumber());
    assertEquals(ToolStatus.IN_CIRCULATION, created.getStatus());
    assertEquals(ToolCondition.NEW, created.getCondition());
    assertSame(drill, created.getType());
    verify(toolRepo).save(created);
  }

  @Test
  public void testCreateToolTypeNotFound() {
    // Arrange: the tool type service reports the missing type
    when(toolTypeService.getToolType(TYPE_ID)).thenThrow(
        new HardwareStoreException(HttpStatus.NOT_FOUND, "Tool type " + TYPE_ID + " not found."));

    // Act and Assert
    assertFailsWith(HttpStatus.NOT_FOUND, "Tool type " + TYPE_ID + " not found.",
        () -> service.createTool(SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID, MANAGER));
    verify(toolRepo, never()).save(any());
  }

  @Test
  public void testCreateToolNullSerialNumber() {
    assertInvalidCreate(null, ToolStatus.IN_CIRCULATION, ToolCondition.NEW);
  }

  @Test
  public void testCreateToolEmptySerialNumber() {
    assertInvalidCreate("", ToolStatus.IN_CIRCULATION, ToolCondition.NEW);
  }

  @Test
  public void testCreateToolNullStatus() {
    assertInvalidCreate(SERIAL, null, ToolCondition.NEW);
  }

  @Test
  public void testCreateToolNullCondition() {
    assertInvalidCreate(SERIAL, ToolStatus.IN_CIRCULATION, null);
  }

  /** Asserts that creating a tool with these values is rejected as a bad request and nothing is saved. */
  private void assertInvalidCreate(String serialNumber, ToolStatus status, ToolCondition condition) {
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(savedToolType(TYPE_ID, "Drill"));
    assertFailsWith(HttpStatus.BAD_REQUEST, "A tool must have a serial number, status, and condition.",
        () -> service.createTool(serialNumber, status, condition, TYPE_ID, MANAGER));
    verify(toolRepo, never()).save(any()); // Check that we never called save on toolRepo.
  }

  @Test
  public void testCreateToolDuplicateSerialNumber() {
    // Arrange
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(savedToolType(TYPE_ID, "Drill"));
    when(toolRepo.existsBySerialNumber(SERIAL)).thenReturn(true);

    // Act and Assert
    assertFailsWith(HttpStatus.CONFLICT, "A tool already exists with the same serial number.",
        () -> service.createTool(SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID, MANAGER));
    verify(toolRepo, never()).save(any());
  }

  // updateTool

  @Test
  public void testUpdateToolSuccessSameSerialNumber() {
    // Arrange
    ToolType drill = savedToolType(TYPE_ID, "Drill");
    Tool existing = savedTool(TOOL_ID, SERIAL, drill);
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(drill);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(existing);

    // Act
    Tool updated = service.updateTool(TOOL_ID, SERIAL, ToolStatus.UNDER_REPAIR, ToolCondition.DAMAGED, TYPE_ID, MANAGER);

    // Assert
    assertSame(existing, updated);
    assertEquals(ToolStatus.UNDER_REPAIR, updated.getStatus());
    assertEquals(ToolCondition.DAMAGED, updated.getCondition());
    // Keeping its own serial number must not count as a duplicate
    verify(toolRepo, never()).existsBySerialNumber(anyString());
    verify(toolRepo).save(existing);
  }

  @Test
  public void testUpdateToolSuccessNewSerialNumberAndType() {
    // Arrange
    ToolType saw = savedToolType(TYPE_ID + 1, "Saw");
    Tool existing = savedTool(TOOL_ID, SERIAL, savedToolType(TYPE_ID, "Drill"));
    when(toolTypeService.getToolType(TYPE_ID + 1)).thenReturn(saw);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(existing);

    // Act
    Tool updated = service.updateTool(TOOL_ID, "SAW-001", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, TYPE_ID + 1, MANAGER);

    // Assert
    assertEquals("SAW-001", updated.getSerialNumber());
    assertEquals(ToolCondition.GOOD, updated.getCondition());
    assertSame(saw, updated.getType());
    verify(toolRepo).existsBySerialNumber("SAW-001");
    verify(toolRepo).save(existing);
  }

  @Test
  public void testUpdateToolNotFound() {
    // Arrange
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(savedToolType(TYPE_ID, "Drill"));
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(null);

    // Act and Assert
    assertFailsWith(HttpStatus.NOT_FOUND, "Tool not found.",
        () -> service.updateTool(TOOL_ID, SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID, MANAGER));
    verify(toolRepo, never()).save(any());
  }

  @Test
  public void testUpdateToolInvalidData() {
    // Arrange
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(savedToolType(TYPE_ID, "Drill"));

    // Act and Assert
    assertFailsWith(HttpStatus.BAD_REQUEST, "A tool must have a serial number, status, and condition.",
        () -> service.updateTool(TOOL_ID, "", ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID, MANAGER));
    verify(toolRepo, never()).save(any());
  }

  @Test
  public void testUpdateToolDuplicateSerialNumber() {
    // Arrange
    ToolType drill = savedToolType(TYPE_ID, "Drill");
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(drill);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(savedTool(TOOL_ID, SERIAL, drill));
    when(toolRepo.existsBySerialNumber("DRILL-002")).thenReturn(true);

    // Act and Assert
    assertFailsWith(HttpStatus.CONFLICT, "Another tool already exists with the same serial number.",
        () -> service.updateTool(TOOL_ID, "DRILL-002", ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID, MANAGER));
    verify(toolRepo, never()).save(any());
  }

  // removeTool

  @Test
  public void testRemoveToolWithoutHistoryIsDeleted() {
    // Arrange
    Tool existing = savedTool(TOOL_ID, SERIAL, savedToolType(TYPE_ID, "Drill"));
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(existing);

    // Act
    service.removeTool(TOOL_ID, MANAGER);

    // Assert
    verify(toolRepo).delete(existing);
    verify(toolRepo, never()).save(any());
  }

  @Test
  public void testRemoveToolWithNotesIsMarkedRemoved() {
    // Arrange
    Tool existing = savedTool(TOOL_ID, SERIAL, savedToolType(TYPE_ID, "Drill"));
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(existing);
    when(toolNoteRepo.existsByTool(existing)).thenReturn(true);

    // Act
    service.removeTool(TOOL_ID, MANAGER);

    // Assert
    assertEquals(ToolStatus.REMOVED, existing.getStatus());
    verify(toolRepo).save(existing);
    verify(toolRepo, never()).delete(any());
  }

  @Test
  public void testRemoveToolWithReservationsIsMarkedRemoved() {
    // Arrange
    Tool existing = savedTool(TOOL_ID, SERIAL, savedToolType(TYPE_ID, "Drill"));
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(existing);
    when(toolReservationRepo.existsByKey_ReservedFor(existing)).thenReturn(true);

    // Act
    service.removeTool(TOOL_ID, MANAGER);

    // Assert
    assertEquals(ToolStatus.REMOVED, existing.getStatus());
    verify(toolRepo).save(existing);
    verify(toolRepo, never()).delete(any());
  }

  @Test
  public void testRemoveToolNotFound() {
    // Arrange
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(null);

    // Act and Assert
    assertFailsWith(HttpStatus.NOT_FOUND, "Tool not found.", () -> service.removeTool(TOOL_ID, MANAGER));
    verify(toolRepo, never()).delete(any());
    verify(toolRepo, never()).save(any());
  }

  // Manager-only writes

  /** Makes the manager check reject the caller, like it does for a non-manager account. */
  private void stubNotManager() {
    when(managerService.findManager(MANAGER)).thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, NOT_MANAGER));
  }

  @Test
  public void testCreateToolNotManager() {
    stubNotManager();
    assertFailsWith(HttpStatus.FORBIDDEN, NOT_MANAGER,
        () -> service.createTool(SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID, MANAGER));
    verify(toolRepo, never()).save(any());
  }

  @Test
  public void testUpdateToolNotManager() {
    stubNotManager();
    assertFailsWith(HttpStatus.FORBIDDEN, NOT_MANAGER,
        () -> service.updateTool(TOOL_ID, SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID, MANAGER));
    verify(toolRepo, never()).save(any());
  }

  @Test
  public void testRemoveToolNotManager() {
    stubNotManager();
    assertFailsWith(HttpStatus.FORBIDDEN, NOT_MANAGER, () -> service.removeTool(TOOL_ID, MANAGER));
    verify(toolRepo, never()).delete(any());
    verify(toolRepo, never()).save(any());
  }

  // Tool status workflow, verification and notes

  private ToolType toolType;
  private Tool tool;
  private Employee employee;

  // Shared fixtures for the verification and notes tests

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
        () -> service.createTool(SERIAL, ToolStatus.AWAITING_INSPECTION, ToolCondition.GOOD, TYPE_ID, MANAGER));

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

    Tool result = service.updateTool(TOOL_ID, SERIAL, ToolStatus.AWAITING_INSPECTION, ToolCondition.FAIR, TYPE_ID, MANAGER);

    assertEquals(ToolStatus.AWAITING_INSPECTION, result.getStatus());
    assertEquals(ToolCondition.FAIR, result.getCondition());
    verify(toolRepo).save(tool);
  }

  private void assertCirculationBlockedFrom(ToolStatus currentStatus) {
    stubToolType();
    tool.setStatus(currentStatus);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.updateTool(TOOL_ID, SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, TYPE_ID, MANAGER));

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

  private ToolNote savedNote(int id, String date, String contents) {
    ToolNote note = new ToolNote(Date.valueOf(date), contents, ToolCondition.GOOD, tool, employee);
    note.setId(id);
    return note;
  }

  @Test
  public void testDescribeToolNotesNewestFirstWithAuthor() {
    ToolNote checkout = savedNote(1, "2026-10-01", "Checked out");
    ToolNote returned = savedNote(2, "2026-10-04", "Returned");
    ToolNote verified = savedNote(3, "2026-10-04", "Verified");
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);
    when(toolNoteRepo.findByToolId(TOOL_ID)).thenReturn(List.of(checkout, verified, returned));
    when(accountRepo.findUsernameByRoleId(EMPLOYEE_ID)).thenReturn(USERNAME);

    List<ToolNoteResponseDto> notes = service.describeToolNotes(TOOL_ID, USERNAME);

    assertEquals(List.of(3, 2, 1), notes.stream().map(ToolNoteResponseDto::getId).toList());
    assertEquals(USERNAME, notes.get(0).getAuthorUsername());
    assertEquals(EMPLOYEE_ID, notes.get(0).getAuthorId());
  }

  @Test
  public void testDescribeToolNotesNotAnEmployee() {
    when(employeeService.findEmployee(USERNAME))
        .thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, "Only employees can perform this action"));

    HardwareStoreException e =
        assertThrows(HardwareStoreException.class, () -> service.describeToolNotes(TOOL_ID, USERNAME));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    verify(toolNoteRepo, never()).findByToolId(TOOL_ID);
    verify(accountRepo, never()).findUsernameByRoleId(anyInt());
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

  @Test
  public void testIsAvailableTrue() {
    // Arrange
    ToolType drill = savedToolType(TYPE_ID, "Drill");
    Tool tool = savedTool(TOOL_ID, "DRILL-001", drill);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);

    List<Service> services = List.of(
      savedRental(Date.valueOf("2000-01-01"), Date.valueOf("2000-01-03")),
      savedRental(Date.valueOf("2000-01-10"), Date.valueOf("2000-02-01")),
      savedRental(Date.valueOf("2000-02-02"), Date.valueOf("2000-02-03")),
      savedRental(Date.valueOf("2000-02-15"), Date.valueOf("2000-02-24")));
    when(toolReservationRepo.findServicesByToolId(1)).thenReturn(services);

    // Act
    assertTrue(service.isAvailable(TOOL_ID, Date.valueOf("2000-01-04"), Date.valueOf("2000-01-04")));
    assertTrue(service.isAvailable(TOOL_ID, Date.valueOf("2000-02-04"), Date.valueOf("2000-02-14")));
    assertTrue(service.isAvailable(TOOL_ID, Date.valueOf("2000-02-25"), Date.valueOf("2000-03-01")));
    assertTrue(service.isAvailable(TOOL_ID, Date.valueOf("1999-12-01"), Date.valueOf("1999-12-31")));
  }

  @Test
  public void testIsAvailableNoReservations() {
    // Arrange
    ToolType drill = savedToolType(TYPE_ID, "Drill");
    Tool tool = savedTool(TOOL_ID, "DRILL-001", drill);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);
    when(toolReservationRepo.findServicesByToolId(TOOL_ID)).thenReturn(List.of());
    // Act
    assertTrue(service.isAvailable(TOOL_ID, Date.valueOf("2000-01-01"), Date.valueOf("2000-12-31")));
  }

  @Test
  public void testIsAvailableFalse() {
    // Arrange
    ToolType drill = savedToolType(TYPE_ID, "Drill");
    Tool tool = savedTool(TOOL_ID, "DRILL-001", drill);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);

    List<Service> services = List.of(
      savedRental(Date.valueOf("2000-01-01"), Date.valueOf("2000-01-03")),
      savedRental(Date.valueOf("2000-01-10"), Date.valueOf("2000-02-01")),
      savedRental(Date.valueOf("2000-02-02"), Date.valueOf("2000-02-03")),
      savedRental(Date.valueOf("2000-02-15"), Date.valueOf("2000-02-24")));
    when(toolReservationRepo.findServicesByToolId(TOOL_ID)).thenReturn(services);

    // Act
    assertFalse(service.isAvailable(TOOL_ID, Date.valueOf("2000-01-02"), Date.valueOf("2000-01-02")));
    assertFalse(service.isAvailable(TOOL_ID, Date.valueOf("2000-01-11"), Date.valueOf("2000-01-12")));
    assertFalse(service.isAvailable(TOOL_ID, Date.valueOf("2000-01-05"), Date.valueOf("2000-01-11")));
    assertFalse(service.isAvailable(TOOL_ID, Date.valueOf("2000-02-20"), Date.valueOf("2000-03-05")));
    assertFalse(service.isAvailable(TOOL_ID, Date.valueOf("2000-02-14"), Date.valueOf("2000-02-25")));
    assertFalse(service.isAvailable(TOOL_ID, Date.valueOf("2000-01-03"), Date.valueOf("2000-01-05")));
    assertFalse(service.isAvailable(TOOL_ID, Date.valueOf("1999-12-30"), Date.valueOf("2000-01-01")));
    assertFalse(service.isAvailable(TOOL_ID, Date.valueOf("2000-02-01"), Date.valueOf("2000-02-02")));
    assertFalse(service.isAvailable(TOOL_ID, Date.valueOf("2000-01-02"), Date.valueOf("2000-01-11")));
    assertFalse(service.isAvailable(TOOL_ID, Date.valueOf("2000-01-01"), Date.valueOf("2000-03-01")));
  }

  @Test
  public void testIsAvailableToolNotInCirculation() {
    // Arrange
    ToolType drill = savedToolType(TYPE_ID, "Drill");
    Tool tool = savedTool(TOOL_ID, "DRILL-001", drill);
    tool.setStatus(ToolStatus.UNDER_REPAIR);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);
    // Act
    assertFalse(service.isAvailable(TOOL_ID, Date.valueOf("2000-01-04"), Date.valueOf("2000-01-09")));
    // Assert
    verify(toolReservationRepo, never()).findServicesByToolId(anyInt());
  }

  @Test
  public void testIsAvailableBadTool() {
    // Arrange
    when(toolRepo.findToolById(99)).thenReturn(null);
    // Act and Assert
    assertFailsWith(HttpStatus.NOT_FOUND, "Tool not found.",
      () -> service.isAvailable(99, Date.valueOf("2000-01-04"), Date.valueOf("2000-01-09")));
  }

  @Test
  public void testIsAvailableBadDate() {
    // Act and Assert
    assertFailsWith(HttpStatus.CONFLICT, "End date cannot preceed start date.",
      () -> service.isAvailable(TOOL_ID, Date.valueOf("2000-01-10"), Date.valueOf("2000-01-09")));
    verify(toolRepo, never()).findToolById(anyInt());
  }

  @Test
  public void testIsAvailableNullDates() {
    // Act and Assert
    assertFailsWith(HttpStatus.BAD_REQUEST, "Start and end dates are required.",
      () -> service.isAvailable(TOOL_ID, null, Date.valueOf("2000-01-04")));
    assertFailsWith(HttpStatus.BAD_REQUEST, "Start and end dates are required.",
      () -> service.isAvailable(TOOL_ID, Date.valueOf("2000-01-04"), null));
    assertFailsWith(HttpStatus.BAD_REQUEST, "Start and end dates are required.",
      () -> service.isAvailable(TOOL_ID, null, null));
    verify(toolRepo, never()).findToolById(anyInt());
  }

}