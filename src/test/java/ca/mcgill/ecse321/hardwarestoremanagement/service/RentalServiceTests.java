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
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.RentalRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.PaymentRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRegistrationRepository;

@ExtendWith(MockitoExtension.class)
public class RentalServiceTests {

  private static final int RENTAL_ID = 42;
  private static final int EMPLOYEE_ID = 7;
  private static final String USERNAME = "test-employee";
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
  private PaymentRepository paymentRepository;
  @Mock
  private WorkshopRegistrationRepository workshopRegistrationRepository;
  @Mock
  private EmployeeService employeeService;

  @InjectMocks
  private RentalService service;

  private Rental rental;
  private Tool drill;
  private Tool saw;
  private Employee employee;

  @BeforeEach
  public void setUp() {
    ToolType drillType = new ToolType("Drill", 24.99, false);
    ToolType sawType = new ToolType("Saw", 19.99, false);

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
    when(employeeService.findEmployee(USERNAME)).thenReturn(employee);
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
    return new ToolReturnRequestDto(Date.valueOf("2026-10-04"), List.of(
        new ToolConditionEntryDto(DRILL_ID, ToolCondition.GOOD, "Clean", false),
        new ToolConditionEntryDto(SAW_ID, ToolCondition.DAMAGED, "Blade cracked", true)));
  }

  // Read methods

  @Test
  public void testGetRental() {
    stubRental();

    assertSame(rental, service.getRental(RENTAL_ID, USERNAME));
  }

  @Test
  public void testGetRentalNotAnEmployee() {
    when(employeeService.findEmployee(USERNAME))
        .thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, "Only employees can perform this action"));

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.getRental(RENTAL_ID, USERNAME));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
  }

  @Test
  public void testGetRentalNotFound() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.getRental(RENTAL_ID, USERNAME));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertEquals(List.of("Rental 42 not found"), e.getErrors());
  }

  @Test
  public void testGetReservedTools() {
    stubRental();
    stubReservations();

    assertEquals(List.of(drill, saw), service.getReservedTools(RENTAL_ID, USERNAME));
  }

  // Checkout

  @Test
  public void testRecordCheckout() {
    rental.setDatePickedUp(null);
    stubRental();
    stubEmployee();
    stubReservations();
    stubSaves();
    ToolCheckoutRequestDto request = new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"),
        List.of(new ToolConditionEntryDto(DRILL_ID, ToolCondition.FAIR, "Scuffed casing", false)));

    Rental result = service.recordCheckout(RENTAL_ID, request, USERNAME);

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
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of()), USERNAME));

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
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of()), USERNAME));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Tool 2 is not available for checkout (status: AWAITING_INSPECTION)"), e.getErrors());
    assertNull(rental.getDatePickedUp());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutRejectsCertificationRequiredToolWithoutCompletedWorkshop() {
    rental.setDatePickedUp(null);
    saw.getType().setRequiresCertification(true);
    when(paymentRepository.findCustomerIdsByServiceId(RENTAL_ID)).thenReturn(List.of(23));
    when(workshopRegistrationRepository
        .existsByCustomer_IdAndWorkshop_Teaches_IdAndCompletedAtIsNotNull(23, saw.getType().getId()))
        .thenReturn(false);
    stubRental();
    stubEmployee();
    stubReservations();

    HardwareStoreException exception = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID,
            new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of()), USERNAME));

    assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    assertEquals(List.of("Customer has not completed the required workshop for tool 2"), exception.getErrors());
    assertNull(rental.getDatePickedUp());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutAllowsCertificationRequiredToolAfterWorkshopCompletion() {
    rental.setDatePickedUp(null);
    saw.getType().setRequiresCertification(true);
    when(paymentRepository.findCustomerIdsByServiceId(RENTAL_ID)).thenReturn(List.of(23));
    when(workshopRegistrationRepository
        .existsByCustomer_IdAndWorkshop_Teaches_IdAndCompletedAtIsNotNull(23, saw.getType().getId()))
        .thenReturn(true);
    stubRental();
    stubEmployee();
    stubReservations();
    when(rentalRepository.save(any(Rental.class))).thenAnswer(returnsFirstArg());

    Rental result = service.recordCheckout(RENTAL_ID,
        new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of()), USERNAME);

    assertEquals(Date.valueOf("2026-10-01"), result.getDatePickedUp());
    verify(workshopRegistrationRepository)
        .existsByCustomer_IdAndWorkshop_Teaches_IdAndCompletedAtIsNotNull(23, saw.getType().getId());
    verify(rentalRepository).save(rental);
  }

  @Test
  public void testRecordCheckoutToolOutWithAnotherRental() {
    rental.setDatePickedUp(null);
    stubRental();
    stubEmployee();
    stubReservations();
    when(toolReservationRepository.isCheckedOutByAnotherRental(DRILL_ID, RENTAL_ID)).thenReturn(true);

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of()), USERNAME));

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
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(Date.valueOf("2026-09-30"), List.of()), USERNAME));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Pickup date cannot be before the rental start date"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutDateAfterRentalEnd() {
    rental.setDatePickedUp(null);
    stubRental();
    stubEmployee();
    stubReservations();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(Date.valueOf("2026-10-06"), List.of()), USERNAME));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Pickup date cannot be after the rental end date"), e.getErrors());
    assertNull(rental.getDatePickedUp());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutDateInFuture() {
    rental.setDatePickedUp(null);
    rental.setEndDate(Date.valueOf(LocalDate.now().plusDays(10)));
    stubRental();
    stubEmployee();
    stubReservations();
    Date tomorrow = Date.valueOf(LocalDate.now().plusDays(1));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(tomorrow, List.of()), USERNAME));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Pickup date cannot be in the future"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutMissingDate() {
    rental.setDatePickedUp(null);
    stubRental();
    stubEmployee();
    stubReservations();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(null, List.of()), USERNAME));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Pickup date is required"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutNotAnEmployee() {
    rental.setDatePickedUp(null);
    when(employeeService.findEmployee(USERNAME))
        .thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, "Only employees can perform this action"));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of()), USERNAME));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    assertNull(rental.getDatePickedUp());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutAlreadyReturned() {
    rental.setDateReturned(Date.valueOf("2026-10-03"));
    stubRental();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of()), USERNAME));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Rental 42 has already been returned"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutToolNotInRental() {
    rental.setDatePickedUp(null);
    stubRental();
    stubEmployee();
    stubReservations();
    ToolCheckoutRequestDto request = new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"),
        List.of(new ToolConditionEntryDto(99, ToolCondition.GOOD, null, false)));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, request, USERNAME));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Tool 99 is not part of rental 42"), e.getErrors());
    assertNull(rental.getDatePickedUp());
    assertNothingSaved();
  }

  @Test
  public void testRecordCheckoutNoReservedTools() {
    rental.setDatePickedUp(null);
    stubRental();
    stubEmployee();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.recordCheckout(RENTAL_ID, new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of()), USERNAME));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Rental 42 has no reserved tools"), e.getErrors());
    assertNull(rental.getDatePickedUp());
    assertNothingSaved();
  }

  // Return

  @Test
  public void testProcessReturnNoReservedTools() {
    stubRental();
    stubEmployee();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, new ToolReturnRequestDto(Date.valueOf("2026-10-04"), List.of()), USERNAME));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Rental 42 has no reserved tools"), e.getErrors());
    assertNull(rental.getDateReturned());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturn() {
    stubRental();
    stubEmployee();
    stubReservations();
    stubSaves();

    Rental result = service.processReturn(RENTAL_ID, validReturnRequest(), USERNAME);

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

    Rental result = service.processReturn(RENTAL_ID, validReturnRequest(), USERNAME);

    assertEquals(ToolStatus.REMOVED, drill.getStatus());
    assertEquals(ToolCondition.GOOD, drill.getCondition());
    assertEquals(2, result.numberOfToolNotes());
    assertEquals(Date.valueOf("2026-10-04"), result.getDateReturned());
    assertEquals(ToolStatus.UNDER_REPAIR, saw.getStatus());
  }

  @Test
  public void testProcessReturnRentalNotFound() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, validReturnRequest(), USERNAME));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnAlreadyReturned() {
    rental.setDateReturned(Date.valueOf("2026-10-03"));
    stubRental();

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, validReturnRequest(), USERNAME));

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
        () -> service.processReturn(RENTAL_ID, validReturnRequest(), USERNAME));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Rental 42 has not been picked up"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnNotAnEmployee() {
    when(employeeService.findEmployee(USERNAME))
        .thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, "Only employees can perform this action"));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, validReturnRequest(), USERNAME));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    assertNull(rental.getDateReturned());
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
        () -> service.processReturn(RENTAL_ID, request, USERNAME));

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
    ToolReturnRequestDto request = new ToolReturnRequestDto(Date.valueOf("2026-10-04"),
        List.of(new ToolConditionEntryDto(DRILL_ID, ToolCondition.GOOD, null, false)));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, request, USERNAME));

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
        () -> service.processReturn(RENTAL_ID, request, USERNAME));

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
        () -> service.processReturn(RENTAL_ID, request, USERNAME));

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
        () -> service.processReturn(RENTAL_ID, request, USERNAME));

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
        () -> service.processReturn(RENTAL_ID, request, USERNAME));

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
        () -> service.processReturn(RENTAL_ID, request, USERNAME));

    assertEquals(List.of("Return date cannot be in the future"), e.getErrors());
    assertNothingSaved();
  }

  @Test
  public void testProcessReturnReportsAllErrors() {
    stubRental();
    stubEmployee();
    stubReservations();
    ToolReturnRequestDto request = new ToolReturnRequestDto(null,
        List.of(new ToolConditionEntryDto(DRILL_ID, null, null, false)));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.processReturn(RENTAL_ID, request, USERNAME));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(3, e.getErrors().size());
    assertTrue(e.getErrors().contains("Return date is required"));
    assertTrue(e.getErrors().contains("Condition is required for tool 1"));
    assertTrue(e.getErrors().contains("Tool 2 from rental 42 is missing from the return"));
    assertNothingSaved();
  }
}
