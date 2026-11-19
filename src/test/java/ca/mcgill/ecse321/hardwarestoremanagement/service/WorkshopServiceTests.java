package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CertificateRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EmployeeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.PaymentRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRegistrationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRepository;

@ExtendWith(MockitoExtension.class)
public class WorkshopServiceTests {

  @Mock
  private WorkshopRepository workshopRepo;
  @Mock
  private WorkshopRegistrationRepository registrationRepo;
  @Mock
  private EmployeeRepository employeeRepo;
  @Mock
  private PaymentRepository paymentRepo;
  @Mock
  private CertificateRepository certificateRepo;
  @Mock
  private ToolReservationRepository toolReservationRepo;
  @Mock
  private ToolTypeService toolTypeService;
  @Mock
  private ManagerService managerService;

  @Mock
  private WorkshopPaymentGateway paymentGateway;

  @InjectMocks
  private WorkshopService service;

  private static final int WORKSHOP_ID = 1;
  private static final int INSTRUCTOR_ID = 5;
  private static final int TYPE_ID = 10;
  private static final String MANAGER = "test-manager";
  private static final LocalDate START = LocalDate.now().plusDays(7);
  private static final LocalDate END = START.plusDays(2);
  private static final LocalTime FROM = LocalTime.of(10, 0);
  private static final LocalTime TO = LocalTime.of(12, 0);

  private Employee instructor;
  private ToolType drill;

  @BeforeEach
  public void setUp() {
    instructor = new Employee();
    instructor.setId(INSTRUCTOR_ID);
    drill = new ToolType("Drill", 20.0, true);
    drill.setId(TYPE_ID);
  }

  // A few helpers

  /** A request with the given values, taught by the test instructor about the drill tool type. */
  private static WorkshopRequestDto request(LocalDate startDate, LocalDate endDate, LocalTime startTime,
      LocalTime endTime, int capacity, double price) {
    return new WorkshopRequestDto(startDate, endDate, startTime, endTime, capacity, price, INSTRUCTOR_ID, TYPE_ID);
  }

  /** A valid request for a 3-day workshop from 10:00 to 12:00. */
  private static WorkshopRequestDto validRequest() {
    return request(START, END, FROM, TO, 10, 49.99);
  }

  /** Creates a workshop with the given ID, as if it had been loaded from the database. */
  private Workshop savedWorkshop(int id, LocalDate startDate, LocalDate endDate, LocalTime startTime,
      LocalTime endTime) {
    Workshop w = new Workshop(Date.valueOf(startDate), Date.valueOf(endDate), Time.valueOf(startTime),
        Time.valueOf(endTime), 10, 49.99, instructor);
    w.setId(id);
    w.setTeaches(drill);
    return w;
  }

  /** Asserts that the action throws a HardwareStoreException with the given status and message. */
  private static void assertFailsWith(HttpStatus status, String message, Executable action) {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, action);
    assertEquals(status, e.getStatus());
    assertEquals(message, e.getMessage());
  }

  private void stubInstructorAndToolType() {
    when(employeeRepo.findEmployeeById(INSTRUCTOR_ID)).thenReturn(instructor);
    when(toolTypeService.getToolType(TYPE_ID)).thenReturn(drill);
  }

  /** Asserts that creating a workshop from this request is rejected as a bad request and nothing is saved. */
  private void assertInvalidCreate(WorkshopRequestDto req, String message) {
    assertFailsWith(HttpStatus.BAD_REQUEST, message, () -> service.createWorkshop(req, MANAGER));
    verify(workshopRepo, never()).save(any());
  }

  // createWorkshop

  @Test
  public void testCreateWorkshopSuccess() {
    stubInstructorAndToolType();
    when(workshopRepo.save(any(Workshop.class))).thenAnswer(returnsFirstArg());

    Workshop created = service.createWorkshop(validRequest(), MANAGER);

    assertEquals(Date.valueOf(START), created.getStartDate());
    assertEquals(Date.valueOf(END), created.getEndDate());
    assertEquals(Time.valueOf(FROM), created.getStartTime());
    assertEquals(Time.valueOf(TO), created.getEndTime());
    assertEquals(10, created.getCapacity());
    assertEquals(49.99, created.getPrice());
    assertSame(instructor, created.getTeacher());
    assertSame(drill, created.getTeaches());
  }

  @Test
  public void testCreateWorkshopNotManager() {
    when(managerService.findManager(MANAGER)).thenThrow(
        new HardwareStoreException(HttpStatus.FORBIDDEN, "Only managers can perform this action"));

    assertFailsWith(HttpStatus.FORBIDDEN, "Only managers can perform this action",
        () -> service.createWorkshop(validRequest(), MANAGER));
    verify(workshopRepo, never()).save(any());
  }

  @Test
  public void testCreateWorkshopMissingDate() {
    assertInvalidCreate(request(null, END, FROM, TO, 10, 49.99), "A workshop must have a start and end date and time.");
  }

  @Test
  public void testCreateWorkshopInThePast() {
    assertInvalidCreate(request(LocalDate.now().minusDays(1), END, FROM, TO, 10, 49.99),
        "A workshop cannot start in the past.");
  }

  @Test
  public void testCreateWorkshopEndDateBeforeStartDate() {
    assertInvalidCreate(request(START, START.minusDays(1), FROM, TO, 10, 49.99),
        "The end date cannot be before the start date.");
  }

  @Test
  public void testCreateWorkshopEndTimeNotAfterStartTime() {
    assertInvalidCreate(request(START, END, FROM, FROM, 10, 49.99), "The end time must be after the start time.");
  }

  @Test
  public void testCreateWorkshopZeroCapacity() {
    assertInvalidCreate(request(START, END, FROM, TO, 0, 49.99), "Capacity must be positive.");
  }

  @Test
  public void testCreateWorkshopNegativePrice() {
    assertInvalidCreate(request(START, END, FROM, TO, 10, -1), "Price cannot be negative.");
  }

  @Test
  public void testCreateWorkshopInstructorNotFound() {
    when(employeeRepo.findEmployeeById(INSTRUCTOR_ID)).thenReturn(null);

    assertFailsWith(HttpStatus.NOT_FOUND, "Instructor not found.", () -> service.createWorkshop(validRequest(), MANAGER));
    verify(workshopRepo, never()).save(any());
  }

  @Test
  public void testCreateWorkshopInstructorBusy() {
    stubInstructorAndToolType();
    Workshop other = savedWorkshop(2, END, END.plusDays(1), LocalTime.of(11, 0), LocalTime.of(13, 0));
    when(workshopRepo.findByTeacher(instructor)).thenReturn(List.of(other));

    assertFailsWith(HttpStatus.CONFLICT, "The instructor already teaches a workshop at that time.",
        () -> service.createWorkshop(validRequest(), MANAGER));
    verify(workshopRepo, never()).save(any());
  }

  @Test
  public void testCreateWorkshopInstructorFreeAtOtherTimes() {
    // Same days but right after it, same time but on later days, and a cancelled one at the same time
    stubInstructorAndToolType();
    Workshop afternoon = savedWorkshop(2, START, END, TO, LocalTime.of(14, 0));
    Workshop later = savedWorkshop(3, END.plusDays(1), END.plusDays(2), FROM, TO);
    Workshop cancelled = savedWorkshop(4, START, END, FROM, TO);
    cancelled.setCancelled(true);
    when(workshopRepo.findByTeacher(instructor)).thenReturn(List.of(afternoon, later, cancelled));

    service.createWorkshop(validRequest(), MANAGER);

    verify(workshopRepo).save(any(Workshop.class));
  }

  // updateWorkshop

  @Test
  public void testUpdateWorkshopSuccess() {
    // The workshop is in the instructor's schedule, but must not conflict with itself
    Workshop existing = savedWorkshop(WORKSHOP_ID, START, END, FROM, TO);
    when(workshopRepo.findWorkshopById(WORKSHOP_ID)).thenReturn(existing);
    stubInstructorAndToolType();
    when(workshopRepo.findByTeacher(instructor)).thenReturn(List.of(existing));
    when(workshopRepo.save(existing)).thenReturn(existing);

    Workshop updated = service.updateWorkshop(WORKSHOP_ID,
        request(START, START, FROM, LocalTime.of(11, 0), 20, 25.0), MANAGER);

    assertEquals(Date.valueOf(START), updated.getEndDate());
    assertEquals(Time.valueOf(LocalTime.of(11, 0)), updated.getEndTime());
    assertEquals(20, updated.getCapacity());
    assertEquals(25.0, updated.getPrice());
  }

  @Test
  public void testUpdateWorkshopNotFound() {
    when(workshopRepo.findWorkshopById(WORKSHOP_ID)).thenReturn(null);

    assertFailsWith(HttpStatus.NOT_FOUND, "Workshop not found.",
        () -> service.updateWorkshop(WORKSHOP_ID, validRequest(), MANAGER));
    verify(workshopRepo, never()).save(any());
  }

  // countRegistrations

  @Test
  public void testCountRegistrations() {
    when(registrationRepo.countByWorkshopId(WORKSHOP_ID)).thenReturn(3L);

    assertEquals(3, service.countRegistrations(WORKSHOP_ID));
  }

  // cancelWorkshop

  @Test
  public void testCancelWorkshopRefundsPayments() {
    Workshop existing = savedWorkshop(WORKSHOP_ID, START, END, FROM, TO);
    when(workshopRepo.findWorkshopById(WORKSHOP_ID)).thenReturn(existing);
    Payment paid = new Payment(49.99, Date.valueOf(LocalDate.now()), Time.valueOf(FROM), new Customer(), existing);
    Payment alreadyRefunded = new Payment(30.0, Date.valueOf(LocalDate.now()), Time.valueOf(FROM), new Customer(),
        existing);
    alreadyRefunded.setRefunded(true);
    when(paymentRepo.findByService(existing)).thenReturn(List.of(paid, alreadyRefunded));
    when(workshopRepo.save(existing)).thenReturn(existing);

    Workshop cancelled = service.cancelWorkshop(WORKSHOP_ID, MANAGER);

    assertEquals(true, cancelled.getCancelled());
    assertEquals(true, paid.getRefunded());
    verify(paymentGateway).refund(49.99);
    verify(paymentGateway, never()).refund(30.0);
    verify(paymentRepo).save(paid);
  }

  @Test
  public void testCancelWorkshopAlreadyCancelled() {
    Workshop existing = savedWorkshop(WORKSHOP_ID, START, END, FROM, TO);
    existing.setCancelled(true);
    when(workshopRepo.findWorkshopById(WORKSHOP_ID)).thenReturn(existing);

    assertFailsWith(HttpStatus.CONFLICT, "The workshop is already cancelled.",
        () -> service.cancelWorkshop(WORKSHOP_ID, MANAGER));
    verify(workshopRepo, never()).save(any());
  }

  @Test
  public void testCancelWorkshopAlreadyStarted() {
    LocalDate yesterday = LocalDate.now().minusDays(1);
    Workshop started = savedWorkshop(WORKSHOP_ID, yesterday, END, FROM, TO);
    when(workshopRepo.findWorkshopById(WORKSHOP_ID)).thenReturn(started);

    assertFailsWith(HttpStatus.CONFLICT, "A workshop that has started cannot be cancelled.",
        () -> service.cancelWorkshop(WORKSHOP_ID, MANAGER));
    verify(paymentGateway, never()).refund(anyDouble());
    verify(workshopRepo, never()).save(any());
  }

  // deleteWorkshop

  @Test
  public void testDeleteWorkshopSuccess() {
    Workshop existing = savedWorkshop(WORKSHOP_ID, START, END, FROM, TO);
    when(workshopRepo.findWorkshopById(WORKSHOP_ID)).thenReturn(existing);

    service.deleteWorkshop(WORKSHOP_ID, MANAGER);

    verify(workshopRepo).delete(existing);
  }

  @Test
  public void testDeleteWorkshopWithPayments() {
    Workshop existing = savedWorkshop(WORKSHOP_ID, START, END, FROM, TO);
    when(workshopRepo.findWorkshopById(WORKSHOP_ID)).thenReturn(existing);
    when(paymentRepo.existsByService(existing)).thenReturn(true);

    assertFailsWith(HttpStatus.CONFLICT, "Customers have already paid for this workshop.",
        () -> service.deleteWorkshop(WORKSHOP_ID, MANAGER));
    verify(workshopRepo, never()).delete(any());
  }

  @Test
  public void testDeleteWorkshopWithCertificates() {
    Workshop existing = savedWorkshop(WORKSHOP_ID, START, END, FROM, TO);
    when(workshopRepo.findWorkshopById(WORKSHOP_ID)).thenReturn(existing);
    when(certificateRepo.existsByEarnedFrom(existing)).thenReturn(true);

    assertFailsWith(HttpStatus.CONFLICT, "Certificates have been issued for this workshop.",
        () -> service.deleteWorkshop(WORKSHOP_ID, MANAGER));
    verify(workshopRepo, never()).delete(any());
  }

  @Test
  public void testDeleteWorkshopWithToolReservations() {
    Workshop existing = savedWorkshop(WORKSHOP_ID, START, END, FROM, TO);
    when(workshopRepo.findWorkshopById(WORKSHOP_ID)).thenReturn(existing);
    when(toolReservationRepo.existsByKey_Reserves(existing)).thenReturn(true);

    assertFailsWith(HttpStatus.CONFLICT, "Tools are reserved for this workshop.",
        () -> service.deleteWorkshop(WORKSHOP_ID, MANAGER));
    verify(workshopRepo, never()).delete(any());
  }
}
