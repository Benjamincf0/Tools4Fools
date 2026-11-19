package ca.mcgill.ecse321.hardwarestoremanagement.service;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.*;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.*;
import java.sql.Date;
import java.sql.Time;
import java.time.*;
import java.util.List;
import java.util.stream.StreamSupport;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkshopRegistrationService {
  private final WorkshopRepository workshops;
  private final WorkshopRegistrationRepository registrations;
  private final CertificateRepository certificates;
  private final EmployeeService employees;
  private final PaymentRepository payments;
  private final AccountRepository accounts;
  private final CustomerRepository customers;
  private final WorkshopPaymentGateway gateway;
  private final DiscountService discounts;
  private final Clock clock;

  public WorkshopRegistrationService(
      WorkshopRepository workshops,
      WorkshopRegistrationRepository registrations,
      CertificateRepository certificates,
      EmployeeService employees,
      PaymentRepository payments,
      AccountRepository accounts,
      CustomerRepository customers,
      WorkshopPaymentGateway gateway,
      DiscountService discounts,
      Clock clock) {
    this.workshops = workshops;
    this.registrations = registrations;
    this.certificates = certificates;
    this.employees = employees;
    this.payments = payments;
    this.accounts = accounts;
    this.customers = customers;
    this.gateway = gateway;
    this.discounts = discounts;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<WorkshopDtos.Response> browse() {
    return StreamSupport.stream(workshops.findAll().spliterator(), false)
        .filter(w -> !w.getCancelled() && start(w).isAfter(clock.instant()))
        .sorted(java.util.Comparator.comparing(this::start))
        .map(w -> new WorkshopDtos.Response(w, registrations.countByWorkshopId(w.getId())))
        .toList();
  }

  @Transactional(readOnly = true)
  public WorkshopDtos.Response details(int id) {
    Workshop workshop = workshops.findWorkshopById(id);
    if (workshop == null) throw error(HttpStatus.NOT_FOUND, "Workshop not found");
    return new WorkshopDtos.Response(workshop, registrations.countByWorkshopId(id));
  }

  @Transactional
  public WorkshopDtos.Completion complete(int workshopId, int registrationId, String username) {
    employees.findEmployee(username);
    Workshop workshop = workshops.findWorkshopById(workshopId);
    if (workshop == null) throw error(HttpStatus.NOT_FOUND, "Workshop not found");
    WorkshopRegistration registration = registrations.findWorkshopRegistrationById(registrationId);
    if (registration == null || registration.getWorkshop().getId() != workshopId)
      throw error(HttpStatus.NOT_FOUND, "Workshop registration not found");
    Certificate certificate =
        certificates.findCertificateByHolder_IdAndEarnedFrom_Id(
            registration.getCustomer().getId(), workshopId);
    if (certificate == null) {
      if (workshop.getEndDate() == null || workshop.getEndTime() == null)
        throw error(HttpStatus.CONFLICT, "Workshop schedule is incomplete");
      if (workshop.getTeaches() == null)
        throw error(HttpStatus.CONFLICT, "Workshop is not associated with a tool type");
      Instant end = LocalDateTime.of(
              workshop.getEndDate().toLocalDate(), workshop.getEndTime().toLocalTime())
          .atZone(clock.getZone())
          .toInstant();
      if (clock.instant().isBefore(end))
        throw error(HttpStatus.CONFLICT, "Workshop has not ended");
      certificate = certificates.save(new Certificate(
          Date.valueOf(LocalDate.now(clock)),
          registration.getCustomer(),
          workshop.getTeaches(),
          workshop));
    }
    return new WorkshopDtos.Completion(registration, certificate);
  }

  /** Payment and registration records commit together; workshop lock protects seat availability. */
  @Transactional
  public WorkshopDtos.Registration register(int actor, int id, String paymentToken) {
    Customer customer = customer(actor);
    Workshop workshop = workshops.findForRegistration(id);
    if (workshop == null) throw error(HttpStatus.NOT_FOUND, "Workshop not found");
    requireCanRegister(customer, workshop, id, paymentToken);
    LocalDateTime now = LocalDateTime.now(clock);
    DiscountService.Pricing pricing =
        discounts.priceWorkshop(customer, workshop.getPrice(), now.toLocalDate());
    gateway.pay(paymentToken, pricing.amount());
    Payment payment = savePayment(pricing, now, customer, workshop);
    return new WorkshopDtos.Registration(
        registrations.save(new WorkshopRegistration(customer, workshop, payment)));
  }

  private void requireCanRegister(Customer customer, Workshop workshop, int id, String paymentToken) {
    if (workshop.getCancelled()) throw error(HttpStatus.CONFLICT, "Workshop has been cancelled");
    if (!clock.instant().isBefore(start(workshop).minus(Duration.ofHours(24))))
      throw error(HttpStatus.CONFLICT, "Registration closes 24 hours before the workshop");
    if (registrations.existsByCustomerIdAndWorkshopId(customer.getId(), id))
      throw error(HttpStatus.CONFLICT, "Already registered for this workshop");
    if (registrations.countByWorkshopId(id) >= workshop.getCapacity())
      throw error(HttpStatus.CONFLICT, "Workshop is full");
    if (paymentToken == null || paymentToken.isBlank())
      throw error(HttpStatus.BAD_REQUEST, "Payment token is required");
    if (!Double.isFinite(workshop.getPrice()) || workshop.getPrice() < 0)
      throw error(HttpStatus.CONFLICT, "Workshop price is invalid");
  }

  private Payment savePayment(
      DiscountService.Pricing pricing, LocalDateTime now, Customer customer, Workshop workshop) {
    Payment payment =
        payments.save(
            new Payment(
                pricing.amount(),
                Date.valueOf(now.toLocalDate()),
                Time.valueOf(now.toLocalTime()),
                customer,
                workshop));
    // Saved with the payment through its cascade; the key needs the payment's ID first.
    pricing.discounts().forEach(discount -> new AppliedDiscount(payment, discount));
    return payment;
  }

  /** Reuse one purchase identity per account, including employees created before FR10. */
  private Customer customer(int accountId) {
    Account account = accounts.findForWorkshopRegistration(accountId);
    if (account == null) throw error(HttpStatus.UNAUTHORIZED, "Login required");
    Customer existing =
        account.getRole().stream()
            .filter(Customer.class::isInstance)
            .map(Customer.class::cast)
            .findFirst()
            .orElse(null);
    if (existing != null) return existing;
    if (account.getRole().stream().noneMatch(Employee.class::isInstance))
      throw error(HttpStatus.FORBIDDEN, "Only customers and employees can register for workshops");
    Customer customer = customers.save(new Customer());
    if (!account.addRole(customer))
      throw error(HttpStatus.CONFLICT, "Account roles are inconsistent");
    accounts.save(account);
    return customer;
  }

  private Instant start(Workshop workshop) {
    if (workshop.getStartDate() == null || workshop.getStartTime() == null)
      throw error(HttpStatus.CONFLICT, "Workshop schedule is incomplete");
    return LocalDateTime.of(
            workshop.getStartDate().toLocalDate(), workshop.getStartTime().toLocalTime())
        .atZone(clock.getZone())
        .toInstant();
  }

  private static HardwareStoreException error(HttpStatus status, String message) {
    return new HardwareStoreException(status, message);
  }
}
