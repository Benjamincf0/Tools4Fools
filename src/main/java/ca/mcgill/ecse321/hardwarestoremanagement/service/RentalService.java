package ca.mcgill.ecse321.hardwarestoremanagement.service;

import java.sql.Date;
import java.sql.Time;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolCheckoutRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolConditionEntryDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolReturnRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.AppliedDiscount;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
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

@Service
public class RentalService {

  private final RentalRepository rentalRepository;
  private final ToolRepository toolRepository;
  private final ToolNoteRepository toolNoteRepository;
  private final ToolReservationRepository toolReservationRepository;
  private final PaymentRepository paymentRepository;
  private final CertificateRepository certificateRepository;
  private final EmployeeService employeeService;
  private final ToolTypeRepository toolTypeRepository;
  private final AccountRepository accountRepository;
  private final CustomerRepository customerRepository;
  private final DiscountService discountService;
  private final WorkshopPaymentGateway paymentGateway;
  private final ToolService toolService;
  private final Clock clock;

  public RentalService(RentalRepository rentalRepository, ToolRepository toolRepository,
      ToolNoteRepository toolNoteRepository, ToolReservationRepository toolReservationRepository,
      PaymentRepository paymentRepository, CertificateRepository certificateRepository,
      EmployeeService employeeService, ToolTypeRepository toolTypeRepository,
      AccountRepository accountRepository,
      CustomerRepository customerRepository, DiscountService discountService,
      WorkshopPaymentGateway paymentGateway, ToolService toolService, Clock clock) {
    this.rentalRepository = rentalRepository;
    this.toolRepository = toolRepository;
    this.toolNoteRepository = toolNoteRepository;
    this.toolReservationRepository = toolReservationRepository;
    this.paymentRepository = paymentRepository;
    this.certificateRepository = certificateRepository;
    this.employeeService = employeeService;
    this.toolTypeRepository = toolTypeRepository;
    this.accountRepository = accountRepository;
    this.customerRepository = customerRepository;
    this.discountService = discountService;
    this.paymentGateway = paymentGateway;
    this.toolService = toolService;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public RentalDtos.QuoteResponse quote(int actorId, RentalDtos.QuoteRequest request) {
    validateBooking(request.quantity(), request.startDate(), request.endDate());
    ToolType toolType = findToolType(request.toolTypeId());
    Customer customer = findExistingCustomer(actorId);
    long days = rentalDays(request.startDate(), request.endDate());

    DiscountService.Pricing pricing =
        discountService.priceRental(customer, toolType, request.quantity(), days, LocalDate.now(clock));

    List<Integer> discountIds = new ArrayList<>();
    for (Discount discount : pricing.discounts()) {
      discountIds.add(discount.getId());
    }
    return new RentalDtos.QuoteResponse(toolType.getId(), request.quantity(), request.startDate(),
        request.endDate(), days, toolType.getDailyRate(), basePrice(toolType, request.quantity(), days),
        pricing.amount(), discountIds);
  }

  /** Reserves the tools, charges the customer and saves the payment in one transaction. */
  @Transactional
  public RentalDtos.Created createRental(int actorId, RentalDtos.CreateRequest request) {
    validateBooking(request.quantity(), request.startDate(), request.endDate());
    if (isBlank(request.paymentToken())) {
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Payment token is required");
    }
    ToolType toolType = findToolType(request.toolTypeId());
    Customer customer = findOrCreateCustomer(actorId);
    if (!hasRequiredCertificate(customer, toolType)) {
      throw new HardwareStoreException(HttpStatus.FORBIDDEN,
          "A certificate for " + toolType.getName() + " is required to rent this tool");
    }
    List<Tool> tools = findAvailableTools(toolType, request.quantity(), request.startDate(), request.endDate());

    long days = rentalDays(request.startDate(), request.endDate());
    LocalDateTime now = LocalDateTime.now(clock);
    DiscountService.Pricing pricing =
        discountService.priceRental(customer, toolType, request.quantity(), days, now.toLocalDate());
    paymentGateway.pay(request.paymentToken(), pricing.amount());

    Rental rental = rentalRepository.save(new Rental(request.startDate(), request.endDate(), null, null));
    Payment payment = savePayment(pricing, now, customer, rental);
    List<Integer> toolIds = reserveTools(tools, rental);
    return new RentalDtos.Created(rental.getId(), payment.getId(), toolIds, request.startDate(),
        request.endDate(), basePrice(toolType, request.quantity(), days), pricing.amount());
  }

  /**
   * Whether the account may rent this tool type: true if it needs no certificate or the customer has one.
   *
   * @throws HardwareStoreException 403 if the account is not a customer or employee, 404 if the tool type does not
   *                                exist
   */
  @Transactional(readOnly = true)
  public boolean hasRequiredCertificate(int actorId, Integer toolTypeId) {
    ToolType toolType = findToolType(toolTypeId);
    return hasRequiredCertificate(findExistingCustomer(actorId), toolType);
  }

  /** The customer is null for an employee who hasn't bought anything yet, so they have no certificates. */
  private boolean hasRequiredCertificate(Customer customer, ToolType toolType) {
    return !toolType.getRequiresCertification() || (customer != null
        && certificateRepository.existsByHolder_IdAndCertifiedFor_Id(customer.getId(), toolType.getId()));
  }

  /**
   * Whether enough tools of this type can be rented for the whole period, using the same search as renting them.
   *
   * @throws HardwareStoreException 400 if the quantity or dates are invalid, 404 if the tool type does not exist
   */
  @Transactional(readOnly = true)
  public boolean isToolTypeAvailable(Integer toolTypeId, Integer quantity, Date startDate, Date endDate) {
    validateBooking(quantity, startDate, endDate);
    ToolType toolType = findToolType(toolTypeId);
    try {
      findAvailableTools(toolType, quantity, startDate, endDate);
      return true;
    } catch (HardwareStoreException e) {
      if (e.getStatus() != HttpStatus.CONFLICT) {
        throw e;
      }
      return false;
    }
  }

  /**
   * Picks the tools of this type to rent.
   *
   * @throws HardwareStoreException 409 if fewer than quantity are available for the whole period
   */
  public List<Tool> findAvailableTools(ToolType toolType, int quantity, Date startDate, Date endDate) {
    List<Tool> tools = new ArrayList<>();
    for (Tool tool : toolRepository.findAll()) {
      if (tools.size() == quantity) {
        break;
      }
      if (tool.getType().getId() == toolType.getId() && toolService.isAvailable(tool.getId(), startDate, endDate)) {
        tools.add(tool);
      }
    }
    if (tools.size() < quantity) {
      throw new HardwareStoreException(HttpStatus.CONFLICT, "Only " + tools.size() + " "
          + toolType.getName() + " tools are available for these dates");
    }
    return tools;
  }

  private Payment savePayment(DiscountService.Pricing pricing, LocalDateTime now, Customer customer, Rental rental) {
    Payment payment = paymentRepository.save(new Payment(pricing.amount(), Date.valueOf(now.toLocalDate()),
        Time.valueOf(now.toLocalTime()), customer, rental));
    // Saved with the payment through its cascade.
    for (Discount discount : pricing.discounts()) {
      new AppliedDiscount(payment, discount);
    }
    return payment;
  }

  private List<Integer> reserveTools(List<Tool> tools, Rental rental) {
    List<Integer> toolIds = new ArrayList<>();
    for (Tool tool : tools) {
      toolReservationRepository.save(new ToolReservation(tool, rental));
      toolIds.add(tool.getId());
    }
    return toolIds;
  }

  /** Lists rentals for employees. A null status returns the active ones: awaiting pickup, then checked out. */
  @Transactional(readOnly = true)
  public List<RentalResponseDto> listRentals(RentalResponseDto.Status status, String username) {
    employeeService.findEmployee(username);
    List<Rental> rentals = new ArrayList<>();
    if (status == null || status == RentalResponseDto.Status.AWAITING_PICKUP) {
      rentals.addAll(rentalRepository.findByDatePickedUpIsNullAndDateReturnedIsNullOrderByStartDateAsc());
    }
    if (status == null || status == RentalResponseDto.Status.CHECKED_OUT) {
      rentals.addAll(rentalRepository.findByDatePickedUpIsNotNullAndDateReturnedIsNullOrderByEndDateAsc());
    }
    if (status == RentalResponseDto.Status.RETURNED) {
      rentals.addAll(rentalRepository.findByDateReturnedIsNotNullOrderByDateReturnedDesc());
    }
    return rentals.stream().map(this::describe).toList();
  }

  /** The rental with its reserved tools and customer, for employees. */
  @Transactional(readOnly = true)
  public RentalResponseDto describeRental(int rentalId, String username) {
    employeeService.findEmployee(username);
    return describe(findRental(rentalId));
  }

  private RentalResponseDto describe(Rental rental) {
    return new RentalResponseDto(rental, findReservedTools(rental.getId()), customerUsername(rental.getId()));
  }

  /** Rentals only reach their customer through the payment, so a rental without one has no customer. */
  private String customerUsername(int rentalId) {
    List<Integer> customerIds = paymentRepository.findCustomerIdsByServiceId(rentalId);
    if (customerIds.size() != 1 || customerIds.get(0) == null) {
      return null;
    }
    return accountRepository.findUsernameByRoleId(customerIds.get(0));
  }

  @Transactional(readOnly = true)
  public Rental getRental(int rentalId, String username) {
    employeeService.findEmployee(username);
    return findRental(rentalId);
  }

  @Transactional(readOnly = true)
  public List<Tool> getReservedTools(int rentalId, String username) {
    employeeService.findEmployee(username);
    findRental(rentalId);
    return findReservedTools(rentalId);
  }

  @Transactional
  public Rental recordCheckout(int rentalId, ToolCheckoutRequestDto request, String username) {
    Employee employee = employeeService.findEmployee(username);
    Rental rental = findRental(rentalId);
    requireNotReturned(rental, rentalId);
    if (rental.getDatePickedUp() != null) {
      throw new HardwareStoreException(HttpStatus.CONFLICT, "Rental " + rentalId + " has already been picked up");
    }

    Map<Integer, Tool> reservedTools = requireReservedTools(rentalId);
    validateWorkshopEligibility(rentalId, reservedTools.values());
    List<ToolConditionEntryDto> entries = entriesOf(request.getTools());
    Date datePickedUp = request.getDatePickedUp();
    List<String> errors = validatePickupDate(datePickedUp, rental);
    errors.addAll(validateToolEntries(entries, reservedTools, rentalId));
    throwIfAny(HttpStatus.BAD_REQUEST, errors);
    throwIfAny(HttpStatus.CONFLICT, findUnavailableForCheckout(reservedTools.values(), rentalId));

    rental.setDatePickedUp(datePickedUp);
    for (ToolConditionEntryDto entry : entries) {
      recordToolCondition(rental, reservedTools.get(entry.getToolId()), employee, datePickedUp, entry);
    }
    return rentalRepository.save(rental);
  }

  @Transactional
  public Rental processReturn(int rentalId, ToolReturnRequestDto request, String username) {
    Employee employee = employeeService.findEmployee(username);
    Rental rental = findRental(rentalId);
    requireNotReturned(rental, rentalId);
    if (rental.getDatePickedUp() == null) {
      throw new HardwareStoreException(HttpStatus.CONFLICT, "Rental " + rentalId + " has not been picked up");
    }

    Map<Integer, Tool> reservedTools = requireReservedTools(rentalId);
    List<ToolConditionEntryDto> entries = entriesOf(request.getTools());
    Date dateReturned = request.getDateReturned();
    List<String> errors = validateReturnDate(dateReturned, rental);
    errors.addAll(validateToolEntries(entries, reservedTools, rentalId));
    errors.addAll(validateReturnedTools(entries, reservedTools, rentalId));
    throwIfAny(HttpStatus.BAD_REQUEST, errors);

    rental.setDateReturned(dateReturned);
    for (ToolConditionEntryDto entry : entries) {
      returnTool(rental, reservedTools.get(entry.getToolId()), employee, dateReturned, entry);
    }
    return rentalRepository.save(rental);
  }

  private void returnTool(Rental rental, Tool tool, Employee employee, Date dateReturned,
      ToolConditionEntryDto entry) {
    // A tool removed from inventory while it was out stays removed.
    if (tool.getStatus() != ToolStatus.REMOVED) {
      tool.setStatus(entry.isNeedsRepair() ? ToolStatus.UNDER_REPAIR : ToolStatus.AWAITING_INSPECTION);
    }
    recordToolCondition(rental, tool, employee, dateReturned, entry);
  }

  private static void requireNotReturned(Rental rental, int rentalId) {
    if (rental.getDateReturned() != null) {
      throw new HardwareStoreException(HttpStatus.CONFLICT, "Rental " + rentalId + " has already been returned");
    }
  }

  private static List<ToolConditionEntryDto> entriesOf(List<ToolConditionEntryDto> tools) {
    return tools == null ? List.of() : tools;
  }

  private static void throwIfAny(HttpStatus status, List<String> errors) {
    if (!errors.isEmpty()) {
      throw new HardwareStoreException(status, errors);
    }
  }

  private static List<String> validatePickupDate(Date datePickedUp, Rental rental) {
    List<String> errors = new ArrayList<>();
    if (datePickedUp == null) {
      errors.add("Pickup date is required");
      return errors;
    }
    if (rental.getStartDate() != null && datePickedUp.before(rental.getStartDate())) {
      errors.add("Pickup date cannot be before the rental start date");
    }
    if (rental.getEndDate() != null && datePickedUp.after(rental.getEndDate())) {
      errors.add("Pickup date cannot be after the rental end date");
    }
    if (datePickedUp.toLocalDate().isAfter(LocalDate.now())) {
      errors.add("Pickup date cannot be in the future");
    }
    return errors;
  }

  private static List<String> validateReturnDate(Date dateReturned, Rental rental) {
    List<String> errors = new ArrayList<>();
    if (dateReturned == null) {
      errors.add("Return date is required");
      return errors;
    }
    if (dateReturned.before(rental.getDatePickedUp())) {
      errors.add("Return date cannot be before the pickup date");
    }
    if (dateReturned.toLocalDate().isAfter(LocalDate.now())) {
      errors.add("Return date cannot be in the future");
    }
    return errors;
  }

  private List<String> findUnavailableForCheckout(Collection<Tool> tools, int rentalId) {
    List<String> unavailable = new ArrayList<>();
    for (Tool tool : tools) {
      if (tool.getStatus() != ToolStatus.IN_CIRCULATION) {
        unavailable.add("Tool " + tool.getId() + " is not available for checkout (status: " + tool.getStatus() + ")");
      } else if (toolReservationRepository.isCheckedOutByAnotherRental(tool.getId(), rentalId)) {
        unavailable.add("Tool " + tool.getId() + " is currently checked out with another rental");
      }
    }
    return unavailable;
  }

  /** Every reserved tool must be returned, and a tool sent to repair needs a reason. */
  private static List<String> validateReturnedTools(List<ToolConditionEntryDto> entries,
      Map<Integer, Tool> reservedTools, int rentalId) {
    List<String> errors = new ArrayList<>();
    Set<Integer> listedToolIds = new HashSet<>();
    for (ToolConditionEntryDto entry : entries) {
      if (entry == null || entry.getToolId() == null) {
        continue;
      }
      listedToolIds.add(entry.getToolId());
      if (entry.isNeedsRepair() && isBlank(entry.getNotes())) {
        errors.add("A repair reason is required for tool " + entry.getToolId());
      }
    }
    for (int toolId : reservedTools.keySet()) {
      if (!listedToolIds.contains(toolId)) {
        errors.add("Tool " + toolId + " from rental " + rentalId + " is missing from the return");
      }
    }
    return errors;
  }

  private static List<String> validateToolEntries(List<ToolConditionEntryDto> entries,
      Map<Integer, Tool> reservedTools, int rentalId) {
    List<String> errors = new ArrayList<>();
    Set<Integer> seen = new HashSet<>();
    for (ToolConditionEntryDto entry : entries) {
      if (entry == null) {
        errors.add("Tool entries must not be empty");
      } else if (entry.getToolId() == null) {
        errors.add("Tool ID is required for every tool entry");
      } else {
        errors.addAll(validateToolEntry(entry, seen, reservedTools, rentalId));
      }
    }
    return errors;
  }

  private static List<String> validateToolEntry(ToolConditionEntryDto entry, Set<Integer> seen,
      Map<Integer, Tool> reservedTools, int rentalId) {
    List<String> errors = new ArrayList<>();
    int toolId = entry.getToolId();
    if (!seen.add(toolId)) {
      errors.add("Tool " + toolId + " is listed more than once");
    } else if (!reservedTools.containsKey(toolId)) {
      errors.add("Tool " + toolId + " is not part of rental " + rentalId);
    }
    if (entry.getCondition() == null) {
      errors.add("Condition is required for tool " + toolId);
    }
    return errors;
  }

  private void recordToolCondition(Rental rental, Tool tool, Employee employee, Date date,
      ToolConditionEntryDto entry) {
    tool.setCondition(entry.getCondition());
    rental.addToolNote(recordNote(tool, employee, date, entry.getNotes(), entry.getCondition()));
    toolRepository.save(tool);
  }

  private ToolNote recordNote(Tool tool, Employee author, Date date, String notes, ToolCondition condition) {
    ToolNote note = new ToolNote(date, notes == null ? "" : notes.trim(), condition, tool, author);
    return toolNoteRepository.save(note);
  }

  private Rental findRental(int rentalId) {
    Rental rental = rentalRepository.findRentalById(rentalId);
    if (rental == null) {
      throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Rental " + rentalId + " not found");
    }
    return rental;
  }

  private Map<Integer, Tool> requireReservedTools(int rentalId) {
    List<Tool> tools = findReservedTools(rentalId);
    if (tools.isEmpty()) {
      throw new HardwareStoreException(HttpStatus.CONFLICT, "Rental " + rentalId + " has no reserved tools");
    }
    return toolsById(tools);
  }

  private List<Tool> findReservedTools(int rentalId) {
    return toolReservationRepository.findByKeyReservesId(rentalId).stream()
        .map(ToolReservation::getReservedFor)
        .toList();
  }

  private void validateWorkshopEligibility(int rentalId, Collection<Tool> tools) {
    List<Tool> restrictedTools = tools.stream()
        .filter(tool -> tool.getType().getRequiresCertification())
        .toList();
    if (restrictedTools.isEmpty()) return;

    List<Integer> customerIds = paymentRepository.findCustomerIdsByServiceId(rentalId);
    if (customerIds.size() != 1 || customerIds.get(0) == null) {
      throw new HardwareStoreException(
          HttpStatus.FORBIDDEN, "A verified customer is required to rent certification-required tools");
    }
    int customerId = customerIds.get(0);
    List<String> errors = new ArrayList<>();
    for (Tool tool : restrictedTools) {
      if (!certificateRepository.existsByHolder_IdAndCertifiedFor_Id(
          customerId, tool.getType().getId())) {
        errors.add("Customer has not completed the required workshop for tool " + tool.getId());
      }
    }
    if (!errors.isEmpty()) throw new HardwareStoreException(HttpStatus.FORBIDDEN, errors);
  }

  private static Map<Integer, Tool> toolsById(List<Tool> tools) {
    Map<Integer, Tool> byId = new LinkedHashMap<>();
    for (Tool tool : tools) {
      byId.put(tool.getId(), tool);
    }
    return byId;
  }

  private void validateBooking(Integer quantity, Date startDate, Date endDate) {
    List<String> errors = new ArrayList<>();
    if (quantity == null || quantity < 1) {
      errors.add("Quantity must be at least 1");
    }
    if (startDate == null || endDate == null) {
      errors.add("Start and end dates are required");
    } else {
      if (endDate.before(startDate)) {
        errors.add("End date cannot be before the start date");
      }
      if (startDate.toLocalDate().isBefore(LocalDate.now(clock))) {
        errors.add("Start date cannot be in the past");
      }
    }
    if (!errors.isEmpty()) {
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, errors);
    }
  }

  private ToolType findToolType(Integer toolTypeId) {
    ToolType toolType = toolTypeId == null ? null : toolTypeRepository.findToolTypeById(toolTypeId);
    if (toolType == null) {
      throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Tool type " + toolTypeId + " not found");
    }
    return toolType;
  }

  /** The end date is the last day of the rental, so a rental starting and ending on the same day is one day. */
  private static long rentalDays(Date startDate, Date endDate) {
    return ChronoUnit.DAYS.between(startDate.toLocalDate(), endDate.toLocalDate()) + 1;
  }

  private static double basePrice(ToolType toolType, int quantity, long days) {
    return Math.round(toolType.getDailyRate() * quantity * days * 100) / 100.0;
  }

  /** For quotes: the account's Customer role, or null for an employee who hasn't bought anything yet. */
  private Customer findExistingCustomer(int accountId) {
    Account account = accountRepository.findAccountById(accountId);
    if (account == null) {
      throw new HardwareStoreException(HttpStatus.UNAUTHORIZED, "Login required");
    }
    return customerRole(account);
  }

  private static Customer customerRole(Account account) {
    boolean isEmployee = false;
    for (UserRole role : account.getRole()) {
      if (role instanceof Customer customer) {
        return customer;
      }
      if (role instanceof Employee) {
        isEmployee = true;
      }
    }
    if (!isEmployee) {
      throw new HardwareStoreException(HttpStatus.FORBIDDEN, "Only customers and employees can rent tools");
    }
    return null;
  }

  /** Same as workshop registration: an employee gets a Customer role the first time they pay for something. */
  private Customer findOrCreateCustomer(int accountId) {
    Account account = accountRepository.findForWorkshopRegistration(accountId);
    if (account == null) {
      throw new HardwareStoreException(HttpStatus.UNAUTHORIZED, "Login required");
    }
    Customer existing = customerRole(account);
    if (existing != null) {
      return existing;
    }
    Customer customer = customerRepository.save(new Customer());
    if (!account.addRole(customer)) {
      throw new HardwareStoreException(HttpStatus.CONFLICT, "Account roles are inconsistent");
    }
    accountRepository.save(account);
    return customer;
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
