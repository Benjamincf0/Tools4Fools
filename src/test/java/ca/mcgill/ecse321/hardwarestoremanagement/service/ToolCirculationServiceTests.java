package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolCheckoutRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolConditionEntryDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolReturnRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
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

@ExtendWith(MockitoExtension.class)
public class ToolCirculationServiceTests {

  private static final int RENTAL_ID = 42;
  private static final int EMPLOYEE_ID = 7;
  private static final int DRILL_ID = 1;
  private static final int SAW_ID = 2;

  @Mock
  private RentalRepository rentalRepository;
  @Mock
  private ToolRepository toolRepository;
  @Mock
  private ToolNoteRepository toolNoteRepository;
  @Mock
  private ToolReservationRepository toolReservationRepository;
  @Mock
  private EmployeeRepository employeeRepository;

  @InjectMocks
  private ToolCirculationService service;

  private Rental rental;
  private Tool drill;
  private Tool saw;
  private Employee employee;

  @BeforeEach
  public void setUp() {
    ToolType drillType = new ToolType("Drill", 24.99, false);
    ToolType sawType = new ToolType("Saw", 19.99, true);

    drill = new Tool("001DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, drillType);
    drill.setId(DRILL_ID);
    saw = new Tool("002SAW", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, sawType);
    saw.setId(SAW_ID);

    employee = new Employee();
    employee.setId(EMPLOYEE_ID);

    rental = new Rental(Date.valueOf("2026-10-01"), Date.valueOf("2026-10-05"), Date.valueOf("2026-10-01"), null);
    rental.setId(RENTAL_ID);
  }

  private void stubRental() {
    when(rentalRepository.findRentalById(RENTAL_ID)).thenReturn(rental);
  }

  private void stubEmployee() {
    when(employeeRepository.findEmployeeById(EMPLOYEE_ID)).thenReturn(employee);
  }

  private void stubReservations() {
    when(toolReservationRepository.findByKeyReservesId(RENTAL_ID))
        .thenReturn(List.of(new ToolReservation(drill, rental), new ToolReservation(saw, rental)));
  }

  private void stubSaves() {
    when(toolNoteRepository.save(any(ToolNote.class))).thenAnswer(returnsFirstArg());
    when(toolRepository.save(any(Tool.class))).thenAnswer(returnsFirstArg());
    when(rentalRepository.save(any(Rental.class))).thenAnswer(returnsFirstArg());
  }

  private void assertNothingSaved() {
    verify(toolNoteRepository, never()).save(any());
    verify(toolRepository, never()).save(any());
    verify(rentalRepository, never()).save(any());
  }

  private ToolReturnRequestDto validReturnRequest() {
    return new ToolReturnRequestDto(EMPLOYEE_ID, Date.valueOf("2026-10-04"), List.of(
        new ToolConditionEntryDto(DRILL_ID, ToolCondition.GOOD, "Clean", false),
        new ToolConditionEntryDto(SAW_ID, ToolCondition.DAMAGED, "Blade cracked", true)));
  }

  // Read methods

  @Test
  public void testGetRental() {
    stubRental();

    assertSame(rental, service.getRental(RENTAL_ID));
  }

  @Test
  public void testGetRentalNotFound() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.getRental(RENTAL_ID));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertEquals(List.of("Rental 42 not found"), e.getErrors());
  }

  @Test
  public void testGetReservedTools() {
    stubRental();
    stubReservations();

    assertEquals(List.of(drill, saw), service.getReservedTools(RENTAL_ID));
  }

  @Test
  public void testGetToolNotes() {
    ToolNote note = new ToolNote(Date.valueOf("2026-10-04"), "Clean", ToolCondition.GOOD, drill, employee);
    when(toolRepository.findToolById(DRILL_ID)).thenReturn(drill);
    when(toolNoteRepository.findByToolId(DRILL_ID)).thenReturn(List.of(note));

    assertEquals(List.of(note), service.getToolNotes(DRILL_ID));
  }

  @Test
  public void testGetToolNotesToolNotFound() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.getToolNotes(99));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    verify(toolNoteRepository, never()).findByToolId(99);
  }

  // Checkout

  @Test
  public void testRecordCheckout() {
    rental.setDatePickedUp(null);
    stubRental();
    stubEmployee();
    stubReservations();
    stubSaves();
    ToolCheckoutRequestDto request = new ToolCheckoutRequestDto(EMPLOYEE_ID, Date.valueOf("2026-10-01"),
        List.of(new ToolConditionEntryDto(DRILL_ID, ToolCondition.FAIR, "Scuffed casing", false)));

    Rental result = service.recordCheckout(RENTAL_ID, request);

    assertEquals(Date.valueOf("2026-10-01"), result.getDatePickedUp());
    assertEquals(ToolCondition.FAIR, drill.getCondition());
    assertEquals(ToolStatus.IN_CIRCULATION, drill.getStatus());
    assertEquals(1, result.numberOfToolNotes());
    ToolNote note = result.getToolNote(0);
    assertEquals("Scuffed casing", note.getContents());
    assertEquals(ToolCondition.FAIR, note.getConditionObserved());
    assertSame(employee, note.getAuthor());
    assertSame(drill, note.getTool());
    verify(toolNoteRepository, times(1)).save(any(ToolNote.class));
    verify(rentalRepository).save(rental);
  }

  @Test
  public void testRecordCheckoutAlreadyPickedUp() {
    stubRental();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(EMPLOYEE_ID, Date.valueOf("2026-10-01"), List.of())));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Rental 42 has already been picked up"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutToolNotInCirculation() {
    rental.setDatePickedUp(null);
    saw.setStatus(ToolStatus.AWAITING_INSPECTION);
    stubRental();
    stubEmployee();
    stubReservations();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(EMPLOYEE_ID, Date.valueOf("2026-10-01"), List.of())));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Tool 2 is not available for checkout (status: AWAITING_INSPECTION)"), e.getErrors());
    assertNull(rental.getDatePickedUp());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutToolOutWithAnotherRental() {
    rental.setDatePickedUp(null);
    stubRental();
    stubEmployee();
    stubReservations();
    when(toolReservationRepository.isCheckedOutByAnotherRental(DRILL_ID, RENTAL_ID)).thenReturn(true);

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(EMPLOYEE_ID, Date.valueOf("2026-10-01"), List.of())));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Tool 1 is currently checked out with another rental"), e.getErrors());
    assertNull(rental.getDatePickedUp());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutDateBeforeRentalStart() {
    rental.setDatePickedUp(null);
    stubRental();
    stubEmployee();
    stubReservations();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(EMPLOYEE_ID, Date.valueOf("2026-09-30"), List.of())));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Pickup date cannot be before the rental start date"), e.getErrors());
    assertNothingSaved();
  }

  // Return

  @Test
  public void testProcessReturn() {
    stubRental();
    stubEmployee();
    stubReservations();
    stubSaves();

    Rental result = service.processReturn(RENTAL_ID, validReturnRequest());

    assertEquals(Date.valueOf("2026-10-04"), result.getDateReturned());
    assertEquals(ToolStatus.AWAITING_INSPECTION, drill.getStatus());
    assertEquals(ToolCondition.GOOD, drill.getCondition());
    assertEquals(ToolStatus.UNDER_REPAIR, saw.getStatus());
    assertEquals(ToolCondition.DAMAGED, saw.getCondition());
    assertEquals(2, result.numberOfToolNotes());
    assertEquals("Blade cracked", result.getToolNote(1).getContents());
    assertSame(employee, result.getToolNote(1).getAuthor());
    verify(toolNoteRepository, times(2)).save(any(ToolNote.class));
    verify(toolRepository).save(drill);
    verify(toolRepository).save(saw);
    verify(rentalRepository).save(rental);
  }

  @Test
  public void testProcessReturnKeepsRemovedStatus() {
    drill.setStatus(ToolStatus.REMOVED);
    stubRental();
    stubEmployee();
    stubReservations();
    stubSaves();

    Rental result = service.processReturn(RENTAL_ID, validReturnRequest());

    assertEquals(ToolStatus.REMOVED, drill.getStatus());
    assertEquals(ToolCondition.GOOD, drill.getCondition());
    assertEquals(2, result.numberOfToolNotes());
    assertEquals(Date.valueOf("2026-10-04"), result.getDateReturned());
    assertEquals(ToolStatus.UNDER_REPAIR, saw.getStatus());
  }

  @Test
  public void testProcessReturnRentalNotFound() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, validReturnRequest()));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnAlreadyReturned() {
    rental.setDateReturned(Date.valueOf("2026-10-03"));
    stubRental();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, validReturnRequest()));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Rental 42 has already been returned"), e.getErrors());
    assertEquals(Date.valueOf("2026-10-03"), rental.getDateReturned());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnNotPickedUp() {
    rental.setDatePickedUp(null);
    stubRental();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, validReturnRequest()));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Rental 42 has not been picked up"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnEmployeeNotFound() {
    stubRental();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, validReturnRequest()));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertEquals(List.of("Employee 7 not found"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnMissingEmployeeId() {
    stubRental();
    ToolReturnRequestDto request = validReturnRequest();
    request.setEmployeeId(null);

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, request));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Employee ID is required"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnMissingToolId() {
    stubRental();
    stubEmployee();
    stubReservations();
    ToolReturnRequestDto request = validReturnRequest();
    request.getTools().get(0).setToolId(null);

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, request));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertTrue(e.getErrors().contains("Tool ID is required for every tool entry"));
    assertTrue(e.getErrors().contains("Tool 1 from rental 42 is missing from the return"));
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnMissingTool() {
    stubRental();
    stubEmployee();
    stubReservations();
    ToolReturnRequestDto request = new ToolReturnRequestDto(EMPLOYEE_ID, Date.valueOf("2026-10-04"),
        List.of(new ToolConditionEntryDto(DRILL_ID, ToolCondition.GOOD, null, false)));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, request));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Tool 2 from rental 42 is missing from the return"), e.getErrors());
    assertNull(rental.getDateReturned());
    assertEquals(ToolStatus.IN_CIRCULATION, drill.getStatus());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnToolNotInRental() {
    stubRental();
    stubEmployee();
    stubReservations();
    ToolReturnRequestDto request = validReturnRequest();
    request.setTools(List.of(request.getTools().get(0), request.getTools().get(1),
        new ToolConditionEntryDto(99, ToolCondition.GOOD, null, false)));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, request));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Tool 99 is not part of rental 42"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnDuplicateTool() {
    stubRental();
    stubEmployee();
    stubReservations();
    ToolReturnRequestDto request = validReturnRequest();
    request.setTools(List.of(request.getTools().get(0), request.getTools().get(1), request.getTools().get(0)));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, request));

    assertEquals(List.of("Tool 1 is listed more than once"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnRepairWithoutReason() {
    stubRental();
    stubEmployee();
    stubReservations();
    ToolReturnRequestDto request = validReturnRequest();
    request.getTools().get(1).setNotes("  ");

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, request));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("A repair reason is required for tool 2"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnDateBeforePickup() {
    stubRental();
    stubEmployee();
    stubReservations();
    ToolReturnRequestDto request = validReturnRequest();
    request.setDateReturned(Date.valueOf("2026-09-30"));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, request));

    assertEquals(List.of("Return date cannot be before the pickup date"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnDateInFuture() {
    stubRental();
    stubEmployee();
    stubReservations();
    ToolReturnRequestDto request = validReturnRequest();
    request.setDateReturned(Date.valueOf(LocalDate.now().plusDays(1)));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, request));

    assertEquals(List.of("Return date cannot be in the future"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnReportsAllErrors() {
    stubRental();
    stubEmployee();
    stubReservations();
    ToolReturnRequestDto request = new ToolReturnRequestDto(EMPLOYEE_ID, null,
        List.of(new ToolConditionEntryDto(DRILL_ID, null, null, false)));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, request));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(3, e.getErrors().size());
    assertTrue(e.getErrors().contains("Return date is required"));
    assertTrue(e.getErrors().contains("Condition is required for tool 1"));
    assertTrue(e.getErrors().contains("Tool 2 from rental 42 is missing from the return"));
    assertNothingSaved();
  }

  // Verification

  @Test
  public void testVerifyToolReadyPassed() {
    drill.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepository.findToolById(DRILL_ID)).thenReturn(drill);
    stubEmployee();
    when(toolNoteRepository.save(any(ToolNote.class))).thenAnswer(returnsFirstArg());
    when(toolRepository.save(any(Tool.class))).thenAnswer(returnsFirstArg());

    Tool result = service.verifyToolReady(DRILL_ID,
        new ToolVerificationRequestDto(EMPLOYEE_ID, ToolCondition.GOOD, true, null));

    assertEquals(ToolStatus.IN_CIRCULATION, result.getStatus());
    assertEquals(ToolCondition.GOOD, result.getCondition());
    assertEquals(1, drill.numberOfNote());
    assertEquals(Date.valueOf(LocalDate.now()), drill.getNote(0).getDate());
    verify(toolNoteRepository).save(any(ToolNote.class));
    verify(toolRepository).save(drill);
  }

  @Test
  public void testVerifyToolReadyFailed() {
    drill.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepository.findToolById(DRILL_ID)).thenReturn(drill);
    stubEmployee();
    when(toolNoteRepository.save(any(ToolNote.class))).thenAnswer(returnsFirstArg());
    when(toolRepository.save(any(Tool.class))).thenAnswer(returnsFirstArg());

    Tool result = service.verifyToolReady(DRILL_ID,
        new ToolVerificationRequestDto(EMPLOYEE_ID, ToolCondition.POOR, false, "Chuck wobbles"));

    assertEquals(ToolStatus.UNDER_REPAIR, result.getStatus());
    assertEquals("Chuck wobbles", drill.getNote(0).getContents());
  }

  @Test
  public void testVerifyToolReadyAfterRepair() {
    drill.setStatus(ToolStatus.UNDER_REPAIR);
    when(toolRepository.findToolById(DRILL_ID)).thenReturn(drill);
    stubEmployee();
    when(toolNoteRepository.save(any(ToolNote.class))).thenAnswer(returnsFirstArg());
    when(toolRepository.save(any(Tool.class))).thenAnswer(returnsFirstArg());

    Tool result = service.verifyToolReady(DRILL_ID,
        new ToolVerificationRequestDto(EMPLOYEE_ID, ToolCondition.GOOD, true, "Repaired"));

    assertEquals(ToolStatus.IN_CIRCULATION, result.getStatus());
  }

  @Test
  public void testVerifyToolReadyNotAwaitingInspection() {
    when(toolRepository.findToolById(DRILL_ID)).thenReturn(drill);
    stubEmployee();

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.verifyToolReady(DRILL_ID,
        new ToolVerificationRequestDto(EMPLOYEE_ID, ToolCondition.GOOD, true, null)));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Tool 1 is not awaiting inspection or repair (status: IN_CIRCULATION)"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testVerifyToolReadyFailedWithoutReason() {
    drill.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepository.findToolById(DRILL_ID)).thenReturn(drill);
    stubEmployee();

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.verifyToolReady(DRILL_ID,
        new ToolVerificationRequestDto(EMPLOYEE_ID, ToolCondition.POOR, false, "")));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("A reason is required when a tool fails verification"), e.getErrors());
    assertEquals(ToolStatus.AWAITING_INSPECTION, drill.getStatus());
    assertNothingSaved();
  }

  @Test
  public void testVerifyToolReadyDamagedCannotPass() {
    drill.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepository.findToolById(DRILL_ID)).thenReturn(drill);
    stubEmployee();

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.verifyToolReady(DRILL_ID,
        new ToolVerificationRequestDto(EMPLOYEE_ID, ToolCondition.DAMAGED, true, null)));

    assertEquals(List.of("A damaged tool cannot be made available for rental"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testVerifyToolReadyMissingCondition() {
    drill.setStatus(ToolStatus.AWAITING_INSPECTION);
    when(toolRepository.findToolById(DRILL_ID)).thenReturn(drill);
    stubEmployee();

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.verifyToolReady(DRILL_ID,
        new ToolVerificationRequestDto(EMPLOYEE_ID, null, true, null)));

    assertEquals(List.of("Condition is required"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testVerifyToolReadyToolNotFound() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.verifyToolReady(99,
        new ToolVerificationRequestDto(EMPLOYEE_ID, ToolCondition.GOOD, true, null)));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertEquals(List.of("Tool 99 not found"), e.getErrors());
    assertNothingSaved();
  }
}
