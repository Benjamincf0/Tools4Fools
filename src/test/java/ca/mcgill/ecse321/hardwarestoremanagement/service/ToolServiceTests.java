package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;

@ExtendWith(MockitoExtension.class)
public class ToolServiceTests {

  @Mock
  private ToolRepository toolRepo;

  @Mock
  private ToolNoteRepository toolNoteRepo;

  @Mock
  private ToolReservationRepository toolReservationRepo;

  @Mock
  private ToolTypeService toolTypeService;

  @InjectMocks
  private ToolService service;

  private static final int TOOL_ID = 1;
  private static final int TYPE_ID = 10;
  private static final String SERIAL = "DRILL-001";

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
    Tool created = service.createTool(SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID);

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
        () -> service.createTool(SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID));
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
        () -> service.createTool(serialNumber, status, condition, TYPE_ID));
    verify(toolRepo, never()).save(any()); // Check that we never called save on toolRepo.
  }

  @Test
  public void testCreateToolDuplicateSerialNumber() {
    // Arrange
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(savedToolType(TYPE_ID, "Drill"));
    when(toolRepo.existsBySerialNumber(SERIAL)).thenReturn(true);

    // Act and Assert
    assertFailsWith(HttpStatus.CONFLICT, "A tool already exists with the same serial number.",
        () -> service.createTool(SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID));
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
    Tool updated = service.updateTool(TOOL_ID, SERIAL, ToolStatus.UNDER_REPAIR, ToolCondition.DAMAGED, TYPE_ID);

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
    Tool updated = service.updateTool(TOOL_ID, "SAW-001", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, TYPE_ID + 1);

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
        () -> service.updateTool(TOOL_ID, SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID));
    verify(toolRepo, never()).save(any());
  }

  @Test
  public void testUpdateToolInvalidData() {
    // Arrange
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(savedToolType(TYPE_ID, "Drill"));

    // Act and Assert
    assertFailsWith(HttpStatus.BAD_REQUEST, "A tool must have a serial number, status, and condition.",
        () -> service.updateTool(TOOL_ID, "", ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID));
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
        () -> service.updateTool(TOOL_ID, "DRILL-002", ToolStatus.IN_CIRCULATION, ToolCondition.NEW, TYPE_ID));
    verify(toolRepo, never()).save(any());
  }

  // removeTool

  @Test
  public void testRemoveToolWithoutHistoryIsDeleted() {
    // Arrange
    Tool existing = savedTool(TOOL_ID, SERIAL, savedToolType(TYPE_ID, "Drill"));
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(existing);

    // Act
    service.removeTool(TOOL_ID);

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
    service.removeTool(TOOL_ID);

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
    service.removeTool(TOOL_ID);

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
    assertFailsWith(HttpStatus.NOT_FOUND, "Tool not found.", () -> service.removeTool(TOOL_ID));
    verify(toolRepo, never()).delete(any());
    verify(toolRepo, never()).save(any());
  }
}
