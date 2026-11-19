package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.*;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.*;
import java.sql.Date;
import java.sql.Time;
import java.time.*;
import org.junit.jupiter.api.*;

class WorkshopRegistrationServiceTests {
  final int actor = 1;
  WorkshopRepository workshops;
  WorkshopRegistrationRepository registrations;
  CertificateRepository certificates;
  EmployeeService employees;
  PaymentRepository payments;
  AccountRepository accounts;
  CustomerRepository customers;
  WorkshopPaymentGateway gateway;
  DiscountService discounts;
  WorkshopRegistrationService service;
  Workshop workshop;
  Clock clock = Clock.fixed(Instant.parse("2026-11-07T15:00:00Z"), ZoneId.of("America/Toronto"));

  @BeforeEach
  void setup() {
    workshops = mock(WorkshopRepository.class);
    registrations = mock(WorkshopRegistrationRepository.class);
    certificates = mock(CertificateRepository.class);
    employees = mock(EmployeeService.class);
    payments = mock(PaymentRepository.class);
    accounts = mock(AccountRepository.class);
    customers = mock(CustomerRepository.class);
    gateway = mock(WorkshopPaymentGateway.class);
    discounts = mock(DiscountService.class);
    when(discounts.priceWorkshop(any(), anyDouble(), any()))
        .thenAnswer(i -> new DiscountService.Pricing(i.getArgument(1), java.util.List.of()));
    service =
        new WorkshopRegistrationService(
          workshops, registrations, certificates, employees, payments, accounts, customers, gateway,
          discounts, clock);
    Account a = new Account("alice", "hash", "a@example.com");
    Customer c = new Customer();
    c.setId(3);
    a.addRole(c);
    when(accounts.findForWorkshopRegistration(actor)).thenReturn(a);
    workshop =
        new Workshop(
            Date.valueOf("2026-11-09"),
            Date.valueOf("2026-11-09"),
            Time.valueOf("10:00:00"),
            Time.valueOf("12:00:00"),
            2,
            40,
            new Employee());
    workshop.setId(1);
    workshop.setTeaches(new ToolType("Drill", 24.99, true));
    when(workshops.findForRegistration(1)).thenReturn(workshop);
    when(payments.save(any())).thenAnswer(i -> i.getArgument(0));
    when(registrations.save(any())).thenAnswer(i -> i.getArgument(0));
    when(certificates.save(any())).thenAnswer(i -> i.getArgument(0));
  }

  @Test
  void successfulRegistrationRecordsServerPrice() {
    var result = service.register(actor, 1, "token");
    assertEquals(40, result.amount());
    verify(gateway).pay("token", 40);
    verify(registrations).save(any());
    verify(payments).save(any());
  }

  @Test
  void loyaltyDiscountChargesReducedPriceAndRecordsIt() {
    Discount loyalty =
        new Discount(
            25,
            0,
            Discount.DiscountRuleType.WORKSHOPS_ATTENDED_IN_LAST_YEAR,
            1,
            Date.valueOf("2026-11-01"),
            Date.valueOf("2026-12-01"),
            false,
            true);
    when(discounts.priceWorkshop(any(), eq(40.0), any()))
        .thenReturn(new DiscountService.Pricing(30, java.util.List.of(loyalty)));

    var result = service.register(actor, 1, "token");

    assertEquals(30, result.amount());
    assertEquals(40, result.originalPrice());
    verify(gateway).pay("token", 30);
    var saved = org.mockito.ArgumentCaptor.forClass(Payment.class);
    verify(payments).save(saved.capture());
    assertEquals(30, saved.getValue().getAmount());
    assertEquals(1, saved.getValue().numberOfAppliedDiscounts());
    assertSame(loyalty, saved.getValue().getAppliedDiscount(0).getDiscount());
  }

  @Test
  void exactCutoffAndLaterAreClosed() {
    workshop.setStartDate(Date.valueOf("2026-11-08"));
    assertEquals(
        409,
        assertThrows(HardwareStoreException.class, () -> service.register(actor, 1, "token"))
            .getStatus()
            .value());
    verifyNoInteractions(gateway);
    verify(payments, never()).save(any());
  }

  @Test
  void oneSecondBeforeCutoffIsOpen() {
    workshop.setStartDate(Date.valueOf("2026-11-08"));
    workshop.setStartTime(Time.valueOf("10:00:01"));
    service.register(actor, 1, "token");
    verify(gateway).pay("token", 40);
  }

  @Test
  void duplicateDoesNotCharge() {
    when(registrations.existsByCustomerIdAndWorkshopId(3, 1)).thenReturn(true);
    assertThrows(HardwareStoreException.class, () -> service.register(actor, 1, "token"));
    verifyNoInteractions(gateway);
  }

  @Test
  void fullWorkshopDoesNotCharge() {
    when(registrations.countByWorkshopId(1)).thenReturn(2L);
    assertThrows(HardwareStoreException.class, () -> service.register(actor, 1, "token"));
    verifyNoInteractions(gateway);
  }

  @Test
  void declinedPaymentWritesNothing() {
    doThrow(
            new HardwareStoreException(
                org.springframework.http.HttpStatus.PAYMENT_REQUIRED, "declined"))
        .when(gateway)
        .pay(anyString(), anyDouble());
    assertThrows(HardwareStoreException.class, () -> service.register(actor, 1, "token"));
    verify(payments, never()).save(any());
    verify(registrations, never()).save(any());
  }

  @Test
  void missingWorkshopIs404() {
    assertEquals(
        404,
        assertThrows(HardwareStoreException.class, () -> service.register(actor, 99, "token"))
            .getStatus()
            .value());
  }

  @Test
  void employeeRecordsCompletionAfterWorkshopEnds() {
    workshop.setEndDate(Date.valueOf("2026-11-06"));
    Customer customer = new Customer();
    Payment payment = new Payment(40, Date.valueOf("2026-11-01"), Time.valueOf("10:00:00"), customer, workshop);
    WorkshopRegistration registration = new WorkshopRegistration(customer, workshop, payment);
    when(workshops.findWorkshopById(1)).thenReturn(workshop);
    when(registrations.findWorkshopRegistrationById(9)).thenReturn(registration);
    when(employees.findEmployee("staff")).thenReturn(new Employee());

    var completion = service.complete(1, 9, "staff");

    assertEquals(Date.valueOf("2026-11-07"), completion.completedAt());
    var saved = org.mockito.ArgumentCaptor.forClass(Certificate.class);
    verify(certificates).save(saved.capture());
    assertEquals(Date.valueOf("2026-11-07"), saved.getValue().getDateIssued());
    assertSame(registration.getCustomer(), saved.getValue().getHolder());
    assertSame(workshop.getTeaches(), saved.getValue().getCertifiedFor());
    assertSame(workshop, saved.getValue().getEarnedFrom());
  }

  @Test
  void repeatedCompletionReusesExistingCertificate() {
    workshop.setEndDate(Date.valueOf("2026-11-06"));
    Customer customer = new Customer();
    Payment payment =
        new Payment(40, Date.valueOf("2026-11-01"), Time.valueOf("10:00:00"), customer, workshop);
    WorkshopRegistration registration = new WorkshopRegistration(customer, workshop, payment);
    Certificate certificate =
        new Certificate(Date.valueOf("2026-11-06"), customer, workshop.getTeaches(), workshop);
    when(workshops.findWorkshopById(1)).thenReturn(workshop);
    when(registrations.findWorkshopRegistrationById(9)).thenReturn(registration);
    when(certificates.findCertificateByHolder_IdAndEarnedFrom_Id(customer.getId(), 1))
        .thenReturn(certificate);
    when(employees.findEmployee("staff")).thenReturn(new Employee());

    var completion = service.complete(1, 9, "staff");

    assertEquals(Date.valueOf("2026-11-06"), completion.completedAt());
    verify(certificates, never()).save(any());
  }

  @Test
  void cannotRecordCompletionBeforeWorkshopEnds() {
    Customer customer = new Customer();
    Payment payment = new Payment(40, Date.valueOf("2026-11-01"), Time.valueOf("10:00:00"), customer, workshop);
    when(workshops.findWorkshopById(1)).thenReturn(workshop);
    when(registrations.findWorkshopRegistrationById(9))
        .thenReturn(new WorkshopRegistration(customer, workshop, payment));
    when(employees.findEmployee("staff")).thenReturn(new Employee());

    assertEquals(
        409,
        assertThrows(HardwareStoreException.class, () -> service.complete(1, 9, "staff"))
            .getStatus().value());
  }

  @Test
  void onlyEmployeesCanRecordCompletion() {
    when(employees.findEmployee("customer"))
        .thenThrow(new HardwareStoreException(org.springframework.http.HttpStatus.FORBIDDEN, "Only employees can perform this action"));

    assertEquals(
        403,
        assertThrows(HardwareStoreException.class, () -> service.complete(1, 9, "customer"))
            .getStatus().value());
  }

  @Test
  void cancelledWorkshopIsHiddenAndCannotBeRegisteredFor() {
    workshop.setCancelled(true);
    when(workshops.findAll()).thenReturn(java.util.List.of(workshop));

    assertTrue(service.browse().isEmpty());
    assertEquals(
        409,
        assertThrows(HardwareStoreException.class, () -> service.register(actor, 1, "token"))
            .getStatus()
            .value());
    verifyNoInteractions(gateway);
  }
}
