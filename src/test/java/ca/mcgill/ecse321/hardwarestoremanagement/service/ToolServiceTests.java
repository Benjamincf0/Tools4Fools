package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

  private static final int TOOL_ID = 1;
  private static final int TYPE_ID = 5;
  private static final String SERIAL = "001DRILL";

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

  private ToolType toolType;
  private Tool tool;

  @BeforeEach
  public void setUp() {
    toolType = new ToolType("Drill", 24.99, false);
    tool = new Tool(SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, toolType);
    tool.setId(TOOL_ID);
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(toolType);
  }

  @Test
  public void testCreateToolAwaitingInspection() {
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
    tool.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);

    Tool result = service.updateTool(TOOL_ID, SERIAL, ToolStatus.AWAITING_INSPECTION, ToolCondition.FAIR, TYPE_ID);

    assertEquals(ToolStatus.AWAITING_INSPECTION, result.getStatus());
    assertEquals(ToolCondition.FAIR, result.getCondition());
    verify(toolRepo).save(tool);
  }

  private void assertCirculationBlockedFrom(ToolStatus currentStatus) {
    tool.setStatus(currentStatus);
    when(toolRepo.findToolById(TOOL_ID)).thenReturn(tool);

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.updateTool(TOOL_ID, SERIAL, ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, TYPE_ID));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals("A tool must pass verification before returning to circulation.", e.getMessage());
    assertEquals(currentStatus, tool.getStatus());
    verify(toolRepo, never()).save(any());
  }
}
