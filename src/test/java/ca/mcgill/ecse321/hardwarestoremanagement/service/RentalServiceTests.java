package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolCheckoutRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolConditionEntryDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolReturnRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount.DiscountRuleType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Manager;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.UserRole;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CustomerRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.PaymentRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CertificateRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.RentalRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;

@ExtendWith(MockitoExtension.class)
public class RentalServiceTests {

  private static final int RENTAL_ID = 42;
  private static final int EMPLOYEE_ID = 7;
  private static final String USERNAME = "test-employee";
  private static final int DRILL_ID = 1;
  private static final int SAW_ID = 2;
  private static final int DRILL_TYPE_ID = 5;
  private static final int SAW_TYPE_ID = 6;
  private static final int ACCOUNT_ID = 9;
  private static final LocalDate TODAY = LocalDate.of(2026, 11, 10);
  private static final Date START = Date.valueOf("2026-11-12");
  private static final Date END = Date.valueOf("2026-11-13");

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
  private CertificateRepository certificateRepository;
  @Mock
  private EmployeeService employeeService;
  @Mock
  private ToolTypeRepository toolTypeRepository;
  @Mock
  private AccountRepository accountRepository;
  @Mock
  private CustomerRepository customerRepository;
  @Mock
  private DiscountService discountService;
  @Mock
  private WorkshopPaymentGateway paymentGateway;
  @Mock
  private ToolService toolService;

  private RentalService service;

  private Rental rental;
  private Tool drill;
  private Tool saw;
  private Employee employee;
  private ToolType drillType;

  @BeforeEach
  public void setUp() {
    Clock clock = Clock.fixed(Instant.parse("2026-11-10T15:00:00Z"), ZoneId.of("America/Toronto"));
    service = new RentalService(rentalRepository, toolRepository, toolNoteRepository, toolReservationRepository,
        paymentRepository, certificateRepository, employeeService, toolTypeRepository, accountRepository,
        customerRepository, discountService, paymentGateway, toolService, clock);

    drillType = new ToolType("Drill", 24.99, false);
    drillType.setId(DRILL_TYPE_ID);
    ToolType sawType = new ToolType("Saw", 19.99, false);
    sawType.setId(SAW_TYPE_ID);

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

  private Rental awaitingPickup(int id) {
    Rental pending = new Rental(Date.valueOf("2026-11-12"), Date.valueOf("2026-11-13"), null, null);
    pending.setId(id);
    return pending;
  }

  @Test
  public void testListRentalsAwaitingPickup() {
    Rental pending = awaitingPickup(43);
    when(rentalRepository.findByDatePickedUpIsNullAndDateReturnedIsNullOrderByStartDateAsc())
        .thenReturn(List.of(pending));
    when(toolReservationRepository.findByKeyReservesId(43)).thenReturn(List.of(new ToolReservation(drill, pending)));

    List<RentalResponseDto> rentals = service.listRentals(RentalResponseDto.Status.AWAITING_PICKUP, USERNAME);

    assertEquals(1, rentals.size());
    assertEquals(43, rentals.get(0).getId());
    assertEquals(RentalResponseDto.Status.AWAITING_PICKUP, rentals.get(0).getStatus());
    assertEquals(1, rentals.get(0).getTools().size());
    verify(rentalRepository, never()).findByDatePickedUpIsNotNullAndDateReturnedIsNullOrderByEndDateAsc();
  }

  @Test
  public void testListRentalsCheckedOut() {
    when(rentalRepository.findByDatePickedUpIsNotNullAndDateReturnedIsNullOrderByEndDateAsc())
        .thenReturn(List.of(rental));
    stubReservations();

    List<RentalResponseDto> rentals = service.listRentals(RentalResponseDto.Status.CHECKED_OUT, USERNAME);

    assertEquals(List.of(RENTAL_ID), rentals.stream().map(RentalResponseDto::getId).toList());
    assertEquals(RentalResponseDto.Status.CHECKED_OUT, rentals.get(0).getStatus());
    verify(rentalRepository, never()).findByDatePickedUpIsNullAndDateReturnedIsNullOrderByStartDateAsc();
  }

  @Test
  public void testListRentalsWithoutStatusReturnsActiveRentals() {
    when(rentalRepository.findByDatePickedUpIsNullAndDateReturnedIsNullOrderByStartDateAsc())
        .thenReturn(List.of(awaitingPickup(43)));
    when(rentalRepository.findByDatePickedUpIsNotNullAndDateReturnedIsNullOrderByEndDateAsc())
        .thenReturn(List.of(rental));

    List<RentalResponseDto> rentals = service.listRentals(null, USERNAME);

    assertEquals(List.of(43, RENTAL_ID), rentals.stream().map(RentalResponseDto::getId).toList());
    verify(rentalRepository, never()).findByDateReturnedIsNotNullOrderByDateReturnedDesc();
  }

  @Test
  public void testListRentalsReturned() {
    rental.setDateReturned(Date.valueOf("2026-10-04"));
    when(rentalRepository.findByDateReturnedIsNotNullOrderByDateReturnedDesc()).thenReturn(List.of(rental));

    List<RentalResponseDto> rentals = service.listRentals(RentalResponseDto.Status.RETURNED, USERNAME);

    assertEquals(RentalResponseDto.Status.RETURNED, rentals.get(0).getStatus());
    assertTrue(rentals.get(0).isReturned());
  }

  @Test
  public void testListRentalsIncludesCustomerUsername() {
    when(rentalRepository.findByDatePickedUpIsNotNullAndDateReturnedIsNullOrderByEndDateAsc())
        .thenReturn(List.of(rental));
    when(paymentRepository.findCustomerIdsByServiceId(RENTAL_ID)).thenReturn(List.of(3));
    when(accountRepository.findUsernameByRoleId(3)).thenReturn("alice");

    List<RentalResponseDto> rentals = service.listRentals(RentalResponseDto.Status.CHECKED_OUT, USERNAME);

    assertEquals("alice", rentals.get(0).getCustomerUsername());
  }

  @Test
  public void testListRentalsWithoutPaymentHasNoCustomer() {
    when(rentalRepository.findByDatePickedUpIsNotNullAndDateReturnedIsNullOrderByEndDateAsc())
        .thenReturn(List.of(rental));

    List<RentalResponseDto> rentals = service.listRentals(RentalResponseDto.Status.CHECKED_OUT, USERNAME);

    assertNull(rentals.get(0).getCustomerUsername());
    verify(accountRepository, never()).findUsernameByRoleId(anyInt());
  }

  @Test
  public void testListRentalsNotAnEmployee() {
    when(employeeService.findEmployee(USERNAME))
        .thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, "Only employees can perform this action"));

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.listRentals(null, USERNAME));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    verifyNoInteractions(rentalRepository);
  }

  @Test
  public void testDescribeRental() {
    stubRental();
    stubReservations();
    when(paymentRepository.findCustomerIdsByServiceId(RENTAL_ID)).thenReturn(List.of(3));
    when(accountRepository.findUsernameByRoleId(3)).thenReturn("alice");

    RentalResponseDto body = service.describeRental(RENTAL_ID, USERNAME);

    assertEquals(RENTAL_ID, body.getId());
    assertEquals(RentalResponseDto.Status.CHECKED_OUT, body.getStatus());
    assertEquals("alice", body.getCustomerUsername());
    assertEquals(2, body.getTools().size());
  }

  @Test
  public void testDescribeRentalNotFound() {
    HardwareStoreException e =
        assertThrows(HardwareStoreException.class, () -> service.describeRental(RENTAL_ID, USERNAME));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
  }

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
  public void testRecordCheckoutRejectsCertificationRequiredToolWithoutCertificate() {
    rental.setDatePickedUp(null);
    saw.getType().setRequiresCertification(true);
    when(paymentRepository.findCustomerIdsByServiceId(RENTAL_ID)).thenReturn(List.of(23));
    when(certificateRepository.existsByHolder_IdAndCertifiedFor_Id(23, saw.getType().getId()))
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
  public void testRecordCheckoutAllowsCertificationRequiredToolWithCertificate() {
    rental.setDatePickedUp(null);
    saw.getType().setRequiresCertification(true);
    when(paymentRepository.findCustomerIdsByServiceId(RENTAL_ID)).thenReturn(List.of(23));
    when(certificateRepository.existsByHolder_IdAndCertifiedFor_Id(23, saw.getType().getId()))
        .thenReturn(true);
    stubRental();
    stubEmployee();
    stubReservations();
    when(rentalRepository.save(any(Rental.class))).thenAnswer(returnsFirstArg());

    Rental result = service.recordCheckout(RENTAL_ID,
        new ToolCheckoutRequestDto(Date.valueOf("2026-10-01"), List.of()), USERNAME);

    assertEquals(Date.valueOf("2026-10-01"), result.getDatePickedUp());
    verify(certificateRepository).existsByHolder_IdAndCertifiedFor_Id(23, saw.getType().getId());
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

  // Quotes and new rentals

  private Account accountWith(UserRole role) {
    Account account = new Account("renter", "hash", "renter@example.com");
    account.addRole(role);
    return account;
  }

  private Discount bulkDiscount() {
    Discount bulk = new Discount(10, 0, DiscountRuleType.TOOL_QUANTITY, 2, Date.valueOf("2026-11-01"),
        Date.valueOf("2026-12-01"), false, false);
    bulk.setId(1);
    return bulk;
  }

  private void stubTwoAvailableDrills() {
    Tool secondDrill = new Tool("003DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, drillType);
    secondDrill.setId(3);
    when(toolRepository.findAll()).thenReturn(List.of(drill, saw, secondDrill));
    when(toolService.isAvailable(DRILL_ID, START, END)).thenReturn(true);
    when(toolService.isAvailable(3, START, END)).thenReturn(true);
  }

  private void stubCreateSaves() {
    when(rentalRepository.save(any(Rental.class))).thenAnswer(invocation -> {
      Rental saved = invocation.getArgument(0);
      saved.setId(50);
      return saved;
    });
    when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
      Payment saved = invocation.getArgument(0);
      saved.setId(60);
      return saved;
    });
  }

  @Test
  public void testQuote() {
    Customer customer = new Customer();
    when(accountRepository.findAccountById(ACCOUNT_ID)).thenReturn(accountWith(customer));
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);
    when(discountService.priceRental(customer, drillType, 2, 2, TODAY))
        .thenReturn(new DiscountService.Pricing(89.96, List.of(bulkDiscount())));

    RentalDtos.QuoteResponse quote =
        service.quote(ACCOUNT_ID, new RentalDtos.QuoteRequest(DRILL_TYPE_ID, 2, START, END));

    assertEquals(2, quote.days());
    assertEquals(24.99, quote.dailyRate());
    assertEquals(99.96, quote.originalPrice()); // 24.99 x 2 tools x 2 days
    assertEquals(89.96, quote.amount());
    assertEquals(List.of(1), quote.discountIds());
  }

  @Test
  public void testQuoteEmployeeWithoutCustomerRole() {
    when(accountRepository.findAccountById(ACCOUNT_ID)).thenReturn(accountWith(employee));
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);
    when(discountService.priceRental(null, drillType, 1, 2, TODAY))
        .thenReturn(new DiscountService.Pricing(49.98, List.of()));

    RentalDtos.QuoteResponse quote =
        service.quote(ACCOUNT_ID, new RentalDtos.QuoteRequest(DRILL_TYPE_ID, 1, START, END));

    assertEquals(49.98, quote.amount());
    assertTrue(quote.discountIds().isEmpty());
    verify(customerRepository, never()).save(any());
  }

  @Test
  public void testQuoteInvalidRequest() {
    RentalDtos.QuoteRequest request =
        new RentalDtos.QuoteRequest(DRILL_TYPE_ID, 0, Date.valueOf("2026-11-05"), Date.valueOf("2026-11-04"));

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.quote(ACCOUNT_ID, request));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Quantity must be at least 1", "End date cannot be before the start date",
        "Start date cannot be in the past"), e.getErrors());
    verifyNoInteractions(discountService);
  }

  @Test
  public void testQuoteToolTypeNotFound() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.quote(ACCOUNT_ID, new RentalDtos.QuoteRequest(99, 1, START, END)));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertEquals(List.of("Tool type 99 not found"), e.getErrors());
  }

  @Test
  public void testQuoteManagerOnlyAccount() {
    when(accountRepository.findAccountById(ACCOUNT_ID)).thenReturn(accountWith(new Manager()));
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.quote(ACCOUNT_ID, new RentalDtos.QuoteRequest(DRILL_TYPE_ID, 1, START, END)));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    assertEquals(List.of("Only customers and employees can rent tools"), e.getErrors());
  }

  @Test
  public void testCreateRental() {
    Customer customer = new Customer();
    when(accountRepository.findForWorkshopRegistration(ACCOUNT_ID)).thenReturn(accountWith(customer));
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);
    stubTwoAvailableDrills();
    when(discountService.priceRental(customer, drillType, 2, 2, TODAY))
        .thenReturn(new DiscountService.Pricing(89.96, List.of(bulkDiscount())));
    stubCreateSaves();

    RentalDtos.Created created = service.createRental(ACCOUNT_ID,
        new RentalDtos.CreateRequest(DRILL_TYPE_ID, 2, START, END, "sim-approved"));

    assertEquals(50, created.rentalId());
    assertEquals(60, created.paymentId());
    assertEquals(List.of(DRILL_ID, 3), created.toolIds());
    assertEquals(99.96, created.originalPrice());
    assertEquals(89.96, created.amount());
    verify(paymentGateway).pay("sim-approved", 89.96);
    verify(toolReservationRepository, times(2)).save(any(ToolReservation.class));

    ArgumentCaptor<Payment> payment = ArgumentCaptor.forClass(Payment.class);
    verify(paymentRepository).save(payment.capture());
    assertSame(customer, payment.getValue().getCustomer());
    assertEquals(1, payment.getValue().getAppliedDiscounts().size());
  }

  @Test
  public void testCreateRentalGivesEmployeeCustomerRole() {
    Account account = accountWith(employee);
    when(accountRepository.findForWorkshopRegistration(ACCOUNT_ID)).thenReturn(account);
    when(customerRepository.save(any(Customer.class))).thenAnswer(returnsFirstArg());
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);
    stubTwoAvailableDrills();
    when(discountService.priceRental(any(Customer.class), eq(drillType), eq(2), eq(2L), eq(TODAY)))
        .thenReturn(new DiscountService.Pricing(99.96, List.of()));
    stubCreateSaves();

    service.createRental(ACCOUNT_ID, new RentalDtos.CreateRequest(DRILL_TYPE_ID, 2, START, END, "sim-approved"));

    assertEquals(2, account.getRole().size());
    ArgumentCaptor<Payment> payment = ArgumentCaptor.forClass(Payment.class);
    verify(paymentRepository).save(payment.capture());
    assertSame(account.getRole().get(1), payment.getValue().getCustomer());
    verify(accountRepository).save(account);
  }

  @Test
  public void testCreateRentalPaymentDeclined() {
    Customer customer = new Customer();
    when(accountRepository.findForWorkshopRegistration(ACCOUNT_ID)).thenReturn(accountWith(customer));
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);
    stubTwoAvailableDrills();
    when(discountService.priceRental(customer, drillType, 2, 2, TODAY))
        .thenReturn(new DiscountService.Pricing(99.96, List.of()));
    doThrow(new HardwareStoreException(HttpStatus.PAYMENT_REQUIRED, "Simulated payment declined"))
        .when(paymentGateway).pay("declined", 99.96);

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.createRental(ACCOUNT_ID,
        new RentalDtos.CreateRequest(DRILL_TYPE_ID, 2, START, END, "declined")));

    assertEquals(HttpStatus.PAYMENT_REQUIRED, e.getStatus());
    verify(rentalRepository, never()).save(any());
    verify(paymentRepository, never()).save(any());
    verify(toolReservationRepository, never()).save(any());
  }

  @Test
  public void testCreateRentalNotEnoughTools() {
    Tool secondDrill = new Tool("003DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, drillType);
    secondDrill.setId(3);
    when(accountRepository.findForWorkshopRegistration(ACCOUNT_ID)).thenReturn(accountWith(new Customer()));
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);
    when(toolRepository.findAll()).thenReturn(List.of(drill, saw, secondDrill));
    when(toolService.isAvailable(DRILL_ID, START, END)).thenReturn(true);
    when(toolService.isAvailable(3, START, END)).thenReturn(false);

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.createRental(ACCOUNT_ID,
        new RentalDtos.CreateRequest(DRILL_TYPE_ID, 2, START, END, "sim-approved")));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Only 1 Drill tools are available for these dates"), e.getErrors());
    verifyNoInteractions(discountService, paymentGateway);
    verify(rentalRepository, never()).save(any());
  }

  @Test
  public void testCreateRentalWithoutRequiredCertificate() {
    ToolType sawType = saw.getType();
    sawType.setRequiresCertification(true);
    Customer customer = new Customer();
    customer.setId(23);
    when(accountRepository.findForWorkshopRegistration(ACCOUNT_ID)).thenReturn(accountWith(customer));
    when(toolTypeRepository.findToolTypeById(SAW_TYPE_ID)).thenReturn(sawType);
    when(certificateRepository.existsByHolder_IdAndCertifiedFor_Id(23, SAW_TYPE_ID)).thenReturn(false);

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.createRental(ACCOUNT_ID,
        new RentalDtos.CreateRequest(SAW_TYPE_ID, 1, START, END, "sim-approved")));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    assertEquals(List.of("A certificate for Saw is required to rent this tool"), e.getErrors());
    verifyNoInteractions(toolService, discountService, paymentGateway);
    verify(rentalRepository, never()).save(any());
    verify(paymentRepository, never()).save(any());
  }

  @Test
  public void testCreateRentalWithRequiredCertificate() {
    ToolType sawType = saw.getType();
    sawType.setRequiresCertification(true);
    Customer customer = new Customer();
    customer.setId(23);
    when(accountRepository.findForWorkshopRegistration(ACCOUNT_ID)).thenReturn(accountWith(customer));
    when(toolTypeRepository.findToolTypeById(SAW_TYPE_ID)).thenReturn(sawType);
    when(certificateRepository.existsByHolder_IdAndCertifiedFor_Id(23, SAW_TYPE_ID)).thenReturn(true);
    when(toolRepository.findAll()).thenReturn(List.of(drill, saw));
    when(toolService.isAvailable(SAW_ID, START, END)).thenReturn(true);
    when(discountService.priceRental(customer, sawType, 1, 2, TODAY))
        .thenReturn(new DiscountService.Pricing(39.98, List.of()));
    stubCreateSaves();

    RentalDtos.Created created = service.createRental(ACCOUNT_ID,
        new RentalDtos.CreateRequest(SAW_TYPE_ID, 1, START, END, "sim-approved"));

    assertEquals(List.of(SAW_ID), created.toolIds());
    assertEquals(39.98, created.amount());
    verify(paymentGateway).pay("sim-approved", 39.98);
  }

  @Test
  public void testCreateRentalSkipsCertificateCheckWhenNotRequired() {
    Customer customer = new Customer();
    when(accountRepository.findForWorkshopRegistration(ACCOUNT_ID)).thenReturn(accountWith(customer));
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);
    stubTwoAvailableDrills();
    when(discountService.priceRental(customer, drillType, 2, 2, TODAY))
        .thenReturn(new DiscountService.Pricing(99.96, List.of()));
    stubCreateSaves();

    service.createRental(ACCOUNT_ID, new RentalDtos.CreateRequest(DRILL_TYPE_ID, 2, START, END, "sim-approved"));

    verifyNoInteractions(certificateRepository);
  }

  @Test
  public void testCreateRentalMissingPaymentToken() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.createRental(ACCOUNT_ID,
        new RentalDtos.CreateRequest(DRILL_TYPE_ID, 1, START, END, " ")));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Payment token is required"), e.getErrors());
    verifyNoInteractions(paymentGateway);
  }

  // Certification

  @Test
  public void testHasRequiredCertificate() {
    saw.getType().setRequiresCertification(true);
    Customer customer = new Customer();
    customer.setId(23);
    when(accountRepository.findAccountById(ACCOUNT_ID)).thenReturn(accountWith(customer));
    when(toolTypeRepository.findToolTypeById(SAW_TYPE_ID)).thenReturn(saw.getType());
    when(certificateRepository.existsByHolder_IdAndCertifiedFor_Id(23, SAW_TYPE_ID)).thenReturn(true);

    assertTrue(service.hasRequiredCertificate(ACCOUNT_ID, SAW_TYPE_ID));
  }

  @Test
  public void testHasRequiredCertificateMissing() {
    saw.getType().setRequiresCertification(true);
    Customer customer = new Customer();
    customer.setId(23);
    when(accountRepository.findAccountById(ACCOUNT_ID)).thenReturn(accountWith(customer));
    when(toolTypeRepository.findToolTypeById(SAW_TYPE_ID)).thenReturn(saw.getType());
    when(certificateRepository.existsByHolder_IdAndCertifiedFor_Id(23, SAW_TYPE_ID)).thenReturn(false);

    assertFalse(service.hasRequiredCertificate(ACCOUNT_ID, SAW_TYPE_ID));
  }

  @Test
  public void testHasRequiredCertificateNotRequired() {
    when(accountRepository.findAccountById(ACCOUNT_ID)).thenReturn(accountWith(new Customer()));
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);

    assertTrue(service.hasRequiredCertificate(ACCOUNT_ID, DRILL_TYPE_ID));
    verifyNoInteractions(certificateRepository);
  }

  @Test
  public void testHasRequiredCertificateEmployeeWithoutCustomerRole() {
    saw.getType().setRequiresCertification(true);
    when(accountRepository.findAccountById(ACCOUNT_ID)).thenReturn(accountWith(employee));
    when(toolTypeRepository.findToolTypeById(SAW_TYPE_ID)).thenReturn(saw.getType());

    assertFalse(service.hasRequiredCertificate(ACCOUNT_ID, SAW_TYPE_ID));
    verify(customerRepository, never()).save(any());
  }

  @Test
  public void testHasRequiredCertificateToolTypeNotFound() {
    HardwareStoreException e =
        assertThrows(HardwareStoreException.class, () -> service.hasRequiredCertificate(ACCOUNT_ID, 99));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
  }

  // Availability

  @Test
  public void testFindAvailableToolsStopsAtQuantity() {
    Tool secondDrill = new Tool("003DRILL", ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, drillType);
    secondDrill.setId(3);
    when(toolRepository.findAll()).thenReturn(List.of(saw, drill, secondDrill));
    when(toolService.isAvailable(DRILL_ID, START, END)).thenReturn(true);

    assertEquals(List.of(drill), service.findAvailableTools(drillType, 1, START, END));
    verify(toolService, never()).isAvailable(SAW_ID, START, END);
    verify(toolService, never()).isAvailable(3, START, END);
  }

  @Test
  public void testFindAvailableToolsNotEnough() {
    when(toolRepository.findAll()).thenReturn(List.of(drill, saw));
    when(toolService.isAvailable(DRILL_ID, START, END)).thenReturn(true);

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.findAvailableTools(drillType, 2, START, END));

    assertEquals(HttpStatus.CONFLICT, e.getStatus());
    assertEquals(List.of("Only 1 Drill tools are available for these dates"), e.getErrors());
  }

  @Test
  public void testIsToolTypeAvailable() {
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);
    stubTwoAvailableDrills();

    assertTrue(service.isToolTypeAvailable(DRILL_TYPE_ID, 2, START, END));
  }

  @Test
  public void testIsToolTypeAvailableNotEnoughTools() {
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);
    stubTwoAvailableDrills();

    assertFalse(service.isToolTypeAvailable(DRILL_TYPE_ID, 3, START, END));
  }

  @Test
  public void testIsToolTypeAvailableInvalidRequest() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.isToolTypeAvailable(
        DRILL_TYPE_ID, 0, Date.valueOf("2026-11-05"), Date.valueOf("2026-11-04")));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Quantity must be at least 1", "End date cannot be before the start date",
        "Start date cannot be in the past"), e.getErrors());
    verifyNoInteractions(toolRepository, toolService);
  }

  @Test
  public void testIsToolTypeAvailableToolTypeNotFound() {
    HardwareStoreException e =
        assertThrows(HardwareStoreException.class, () -> service.isToolTypeAvailable(99, 1, START, END));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertEquals(List.of("Tool type 99 not found"), e.getErrors());
  }

  /** Only "not enough tools" means unavailable; other errors must not be hidden. */
  @Test
  public void testIsToolTypeAvailableOtherErrorIsThrown() {
    when(toolTypeRepository.findToolTypeById(DRILL_TYPE_ID)).thenReturn(drillType);
    when(toolRepository.findAll()).thenReturn(List.of(drill));
    when(toolService.isAvailable(DRILL_ID, START, END))
        .thenThrow(new HardwareStoreException(HttpStatus.NOT_FOUND, "Tool 1 not found"));

    HardwareStoreException e =
        assertThrows(HardwareStoreException.class, () -> service.isToolTypeAvailable(DRILL_TYPE_ID, 1, START, END));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
  }
}
