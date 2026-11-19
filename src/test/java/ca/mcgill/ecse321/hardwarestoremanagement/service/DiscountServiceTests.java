package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.DiscountRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.DiscountResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.IncentiveProgressDto;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount.DiscountRuleType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.EligibleToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AppliedDiscountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CertificateRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.DiscountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EligibleToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.PaymentRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;

@ExtendWith(MockitoExtension.class)
public class DiscountServiceTests {

  private static final String MANAGER = "manager";
  private static final String CUSTOMER = "customer";
  private static final LocalDate TODAY = LocalDate.of(2026, 11, 10);
  private static final Date START = Date.valueOf(TODAY.minusDays(1));
  private static final Date END = Date.valueOf(TODAY.plusDays(30));
  private static final DiscountRuleType WORKSHOPS = DiscountRuleType.WORKSHOPS_ATTENDED_IN_LAST_YEAR;
  private static final DiscountRuleType TOOLS = DiscountRuleType.TOOLS_RENTED_IN_LAST_MONTH;

  @Mock
  private DiscountRepository discountRepository;
  @Mock
  private EligibleToolTypeRepository eligibleToolTypeRepository;
  @Mock
  private AppliedDiscountRepository appliedDiscountRepository;
  @Mock
  private ToolTypeRepository toolTypeRepository;
  @Mock
  private CertificateRepository certificateRepository;
  @Mock
  private PaymentRepository paymentRepository;
  @Mock
  private ManagerService managerService;
  @Mock
  private CustomerService customerService;

  private DiscountService service;
  private Customer customer;
  private ToolType drillType;

  @BeforeEach
  public void setUp() {
    Clock clock = Clock.fixed(Instant.parse("2026-11-10T15:00:00Z"), ZoneId.of("America/Toronto"));
    service = new DiscountService(discountRepository, eligibleToolTypeRepository, appliedDiscountRepository,
        toolTypeRepository, certificateRepository, paymentRepository, managerService, customerService, clock);
    customer = new Customer();
    customer.setId(3);
    drillType = new ToolType("Drill", 24.99, false);
    drillType.setId(5);
  }

  private static DiscountRequestDto request(double percentage, double fixed, DiscountRuleType rule, double threshold,
      Date start, Date end, boolean appliesToWorkshop, List<Integer> toolTypeIds) {
    return new DiscountRequestDto(percentage, fixed, rule, threshold, start, end, false, appliesToWorkshop,
        toolTypeIds);
  }

  private static DiscountRequestDto validWorkshopRequest() {
    return request(10, 0, WORKSHOPS, 2, START, END, true, List.of());
  }

  private static Discount discount(int id, double percentage, double fixed, DiscountRuleType rule, double threshold,
      boolean combinable, boolean appliesToWorkshop) {
    Discount discount = new Discount(percentage, fixed, rule, threshold, START, END, combinable, appliesToWorkshop);
    discount.setId(id);
    return discount;
  }

  private void assertBadRequest(DiscountRequestDto request, List<String> errors) {
    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.createDiscount(request, MANAGER));
    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(errors, e.getErrors());
    verify(discountRepository, never()).save(any());
  }

  // Configuration

  @Test
  public void testCreateWorkshopDiscount() {
    when(discountRepository.save(any(Discount.class))).thenAnswer(returnsFirstArg());

    DiscountResponseDto response = service.createDiscount(validWorkshopRequest(), MANAGER);

    assertEquals(10, response.percentageDiscount());
    assertEquals(WORKSHOPS, response.ruleType());
    assertEquals(2, response.threshold());
    assertTrue(response.appliesToWorkshop());
    assertEquals(List.of(), response.eligibleToolTypeIds());
    verify(managerService).findManager(MANAGER);
    verify(eligibleToolTypeRepository, never()).save(any());
  }

  @Test
  public void testCreateRentalDiscountWithToolTypes() {
    when(discountRepository.save(any(Discount.class))).thenAnswer(returnsFirstArg());
    when(toolTypeRepository.findToolTypeById(5)).thenReturn(drillType);

    service.createDiscount(request(0, 5, TOOLS, 3, START, END, false, List.of(5, 5)), MANAGER);

    verify(eligibleToolTypeRepository, times(1)).save(any(EligibleToolType.class));
  }

  @Test
  public void testCreateDiscountNotManager() {
    when(managerService.findManager(CUSTOMER))
        .thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, "Only managers can perform this action"));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.createDiscount(validWorkshopRequest(), CUSTOMER));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    verify(discountRepository, never()).save(any());
  }

  @Test
  public void testCreateToolQuantityDiscount() {
    when(discountRepository.save(any(Discount.class))).thenAnswer(returnsFirstArg());
    when(toolTypeRepository.findToolTypeById(5)).thenReturn(drillType);

    DiscountResponseDto response = service.createDiscount(
        request(10, 0, DiscountRuleType.TOOL_QUANTITY, 3, START, END, false, List.of(5)), MANAGER);

    assertEquals(DiscountRuleType.TOOL_QUANTITY, response.ruleType());
    assertEquals(3, response.threshold());
    verify(eligibleToolTypeRepository, times(1)).save(any(EligibleToolType.class));
  }

  @Test
  public void testCreateDiscountUnsupportedRuleType() {
    assertBadRequest(request(10, 0, DiscountRuleType.PURCHASE_AMOUNT, 2, START, END, false, List.of()),
        List.of("Rule type must be TOOL_QUANTITY, TOOLS_RENTED_IN_LAST_MONTH or WORKSHOPS_ATTENDED_IN_LAST_YEAR"));
  }

  @Test
  public void testCreateToolQuantityDiscountForWorkshop() {
    assertBadRequest(request(10, 0, DiscountRuleType.TOOL_QUANTITY, 2, START, END, true, List.of()),
        List.of("Tool quantity discounts only apply to rentals"));
  }

  @Test
  public void testCreateDiscountMissingRuleType() {
    assertBadRequest(request(10, 0, null, 2, START, END, true, List.of()), List.of("Rule type is required"));
  }

  @Test
  public void testCreateDiscountBothAmounts() {
    assertBadRequest(request(10, 5, WORKSHOPS, 2, START, END, true, List.of()),
        List.of("Exactly one of percentageDiscount or fixedDiscount must be set"));
  }

  @Test
  public void testCreateDiscountNoAmount() {
    assertBadRequest(request(0, 0, WORKSHOPS, 2, START, END, true, List.of()),
        List.of("Exactly one of percentageDiscount or fixedDiscount must be set"));
  }

  @Test
  public void testCreateDiscountPercentageOver100() {
    assertBadRequest(request(150, 0, WORKSHOPS, 2, START, END, true, List.of()),
        List.of("Percentage discount must be between 0 and 100"));
  }

  @Test
  public void testCreateDiscountNegativeFixedAmount() {
    assertBadRequest(request(0, -5, WORKSHOPS, 2, START, END, true, List.of()),
        List.of("Fixed discount cannot be negative"));
  }

  @Test
  public void testCreateDiscountReportsAllErrors() {
    assertBadRequest(request(10, 0, WORKSHOPS, 0, END, START, true, List.of(5)), List.of(
        "Threshold must be at least 1",
        "Start date must be before end date",
        "Eligible tool types only apply to rental discounts"));
  }

  @Test
  public void testCreateDiscountSameStartAndEndDate() {
    assertBadRequest(request(10, 0, WORKSHOPS, 2, START, START, true, List.of()),
        List.of("Start date must be before end date"));
  }

  @Test
  public void testCreateDiscountMissingDates() {
    assertBadRequest(request(10, 0, WORKSHOPS, 2, null, END, true, List.of()),
        List.of("Start and end dates are required"));
  }

  @Test
  public void testCreateDiscountUnknownToolType() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.createDiscount(request(0, 5, TOOLS, 3, START, END, false, List.of(99)), MANAGER));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertEquals(List.of("Tool type 99 not found"), e.getErrors());
    verify(discountRepository, never()).save(any());
  }

  @Test
  public void testGetDiscounts() {
    when(discountRepository.findAll()).thenReturn(List.of(discount(1, 10, 0, WORKSHOPS, 2, false, true)));

    List<DiscountResponseDto> discounts = service.getDiscounts(MANAGER);

    assertEquals(1, discounts.size());
    assertEquals(1, discounts.get(0).id());
  }

  @Test
  public void testGetDiscountNotFound() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.getDiscount(42, MANAGER));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertEquals(List.of("Discount 42 not found"), e.getErrors());
  }

  @Test
  public void testUpdateDiscountReplacesToolTypes() {
    Discount existing = discount(1, 10, 0, TOOLS, 2, false, false);
    List<EligibleToolType> oldTypes = List.of(new EligibleToolType(existing, new ToolType("Saw", 9.99, false)));
    when(discountRepository.findDiscountById(1)).thenReturn(existing);
    when(toolTypeRepository.findToolTypeById(5)).thenReturn(drillType);
    when(eligibleToolTypeRepository.findByKey_Discount_Id(1)).thenReturn(oldTypes);

    DiscountResponseDto response =
        service.updateDiscount(1, request(0, 7, TOOLS, 4, START, END, false, List.of(5)), MANAGER);

    assertEquals(7, existing.getFixedDiscount());
    assertEquals(0, existing.getPercentageDiscount());
    assertEquals(4, existing.getThreshold());
    assertEquals(1, response.id());
    verify(discountRepository).save(existing);
    verify(eligibleToolTypeRepository).deleteAll(oldTypes);
    verify(eligibleToolTypeRepository).save(any(EligibleToolType.class));
  }

  @Test
  public void testUpdateDiscountInvalid() {
    when(discountRepository.findDiscountById(1)).thenReturn(discount(1, 10, 0, WORKSHOPS, 2, false, true));

    HardwareStoreException e = assertThrows(HardwareStoreException.class,
        () -> service.updateDiscount(1, request(10, 0, WORKSHOPS, 0, START, END, true, List.of()), MANAGER));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    verify(discountRepository, never()).save(any());
  }

  @Test
  public void testDeleteUnusedDiscount() {
    Discount existing = discount(1, 10, 0, WORKSHOPS, 2, false, true);
    when(discountRepository.findDiscountById(1)).thenReturn(existing);

    Optional<DiscountResponseDto> result = service.deleteDiscount(1, MANAGER);

    assertTrue(result.isEmpty());
    verify(discountRepository).delete(existing);
  }

  @Test
  public void testDeleteUsedDiscountEndsIt() {
    Discount existing = discount(1, 10, 0, WORKSHOPS, 2, false, true);
    when(discountRepository.findDiscountById(1)).thenReturn(existing);
    when(appliedDiscountRepository.existsByKey_Discount_Id(1)).thenReturn(true);

    Optional<DiscountResponseDto> result = service.deleteDiscount(1, MANAGER);

    assertTrue(result.isPresent());
    assertEquals(Date.valueOf(TODAY), existing.getEndDate());
    verify(discountRepository).save(existing);
    verify(discountRepository, never()).delete(any());
  }

  @Test
  public void testDeleteUsedDiscountNotStartedYet() {
    Date start = Date.valueOf(TODAY.plusDays(5));
    Discount existing = new Discount(10, 0, WORKSHOPS, 2, start, END, false, true);
    existing.setId(1);
    when(discountRepository.findDiscountById(1)).thenReturn(existing);
    when(appliedDiscountRepository.existsByKey_Discount_Id(1)).thenReturn(true);

    service.deleteDiscount(1, MANAGER);

    assertEquals(start, existing.getEndDate());
    verify(discountRepository).save(existing);
  }

  @Test
  public void testDeleteUsedDiscountAlreadyEnded() {
    Date end = Date.valueOf(TODAY.minusDays(1));
    Discount existing = new Discount(10, 0, WORKSHOPS, 2, Date.valueOf(TODAY.minusDays(10)), end, false, true);
    existing.setId(1);
    when(discountRepository.findDiscountById(1)).thenReturn(existing);
    when(appliedDiscountRepository.existsByKey_Discount_Id(1)).thenReturn(true);

    service.deleteDiscount(1, MANAGER);

    assertEquals(end, existing.getEndDate());
    verify(discountRepository, never()).save(any());
  }

  // Eligibility and pricing

  @Test
  public void testWorkshopDiscountBelowThreshold() {
    when(discountRepository.findActiveOn(Date.valueOf(TODAY)))
        .thenReturn(List.of(discount(1, 25, 0, WORKSHOPS, 3, false, true)));
    when(certificateRepository.countByHolder_IdAndDateIssuedBetween(eq(3), any(), any())).thenReturn(2L);

    DiscountService.Pricing pricing = service.priceWorkshop(customer, 40, TODAY);

    assertEquals(40, pricing.amount());
    assertTrue(pricing.discounts().isEmpty());
  }

  @Test
  public void testWorkshopDiscountAtThreshold() {
    Discount loyalty = discount(1, 25, 0, WORKSHOPS, 2, false, true);
    when(discountRepository.findActiveOn(Date.valueOf(TODAY))).thenReturn(List.of(loyalty));
    when(certificateRepository.countByHolder_IdAndDateIssuedBetween(eq(3), any(), any())).thenReturn(2L);

    DiscountService.Pricing pricing = service.priceWorkshop(customer, 40, TODAY);

    assertEquals(30, pricing.amount());
    assertEquals(List.of(loyalty), pricing.discounts());
  }

  @Test
  public void testWorkshopPricingIgnoresRentalAndBundleDiscounts() {
    when(discountRepository.findActiveOn(Date.valueOf(TODAY))).thenReturn(List.of(
        discount(1, 25, 0, TOOLS, 1, false, false),
        discount(2, 50, 0, DiscountRuleType.TOOL_QUANTITY, 1, false, true)));

    DiscountService.Pricing pricing = service.priceWorkshop(customer, 40, TODAY);

    assertEquals(40, pricing.amount());
    assertTrue(pricing.discounts().isEmpty());
  }

  @Test
  public void testRentalDiscountForMatchingToolType() {
    Discount loyalty = discount(1, 0, 10, TOOLS, 3, false, false);
    when(discountRepository.findActiveOn(Date.valueOf(TODAY))).thenReturn(List.of(loyalty));
    when(paymentRepository.countToolsRentedSince(eq(3), any())).thenReturn(3L);
    when(eligibleToolTypeRepository.findByKey_Discount_Id(1))
        .thenReturn(List.of(new EligibleToolType(loyalty, drillType)));

    DiscountService.Pricing pricing = service.priceRental(customer, drillType, 1, 2, TODAY);

    assertEquals(39.98, pricing.amount());
    assertEquals(List.of(loyalty), pricing.discounts());
  }

  @Test
  public void testRentalDiscountForOtherToolType() {
    Discount loyalty = discount(1, 0, 10, TOOLS, 3, false, false);
    ToolType saw = new ToolType("Saw", 9.99, false);
    saw.setId(6);
    when(discountRepository.findActiveOn(Date.valueOf(TODAY))).thenReturn(List.of(loyalty));
    when(eligibleToolTypeRepository.findByKey_Discount_Id(1))
        .thenReturn(List.of(new EligibleToolType(loyalty, drillType)));

    DiscountService.Pricing pricing = service.priceRental(customer, saw, 1, 2, TODAY);

    assertEquals(19.98, pricing.amount());
    assertTrue(pricing.discounts().isEmpty());
  }

  @Test
  public void testRentalDiscountWithoutToolTypeLimit() {
    Discount loyalty = discount(1, 20, 0, TOOLS, 1, false, false);
    when(discountRepository.findActiveOn(Date.valueOf(TODAY))).thenReturn(List.of(loyalty));
    when(paymentRepository.countToolsRentedSince(eq(3), any())).thenReturn(1L);

    DiscountService.Pricing pricing = service.priceRental(customer, drillType, 1, 2, TODAY);

    assertEquals(39.98, pricing.amount());
  }

  @Test
  public void testBulkDiscountAtThreshold() {
    Discount bulk = discount(1, 10, 0, DiscountRuleType.TOOL_QUANTITY, 3, false, false);
    when(discountRepository.findActiveOn(Date.valueOf(TODAY))).thenReturn(List.of(bulk));
    when(eligibleToolTypeRepository.findByKey_Discount_Id(1))
        .thenReturn(List.of(new EligibleToolType(bulk, drillType)));

    // No customer needed: bulk discounts only depend on the order.
    DiscountService.Pricing pricing = service.priceRental(null, drillType, 3, 1, TODAY);

    assertEquals(67.47, pricing.amount()); // 24.99 x 3 = 74.97, minus 10%
    assertEquals(List.of(bulk), pricing.discounts());
  }

  @Test
  public void testBulkDiscountBelowThreshold() {
    Discount bulk = discount(1, 10, 0, DiscountRuleType.TOOL_QUANTITY, 3, false, false);
    when(discountRepository.findActiveOn(Date.valueOf(TODAY))).thenReturn(List.of(bulk));

    DiscountService.Pricing pricing = service.priceRental(customer, drillType, 2, 1, TODAY);

    assertEquals(49.98, pricing.amount());
    assertTrue(pricing.discounts().isEmpty());
  }

  @Test
  public void testBulkDiscountForOtherToolType() {
    Discount bulk = discount(1, 10, 0, DiscountRuleType.TOOL_QUANTITY, 3, false, false);
    ToolType saw = new ToolType("Saw", 9.99, false);
    saw.setId(6);
    when(discountRepository.findActiveOn(Date.valueOf(TODAY))).thenReturn(List.of(bulk));
    when(eligibleToolTypeRepository.findByKey_Discount_Id(1))
        .thenReturn(List.of(new EligibleToolType(bulk, drillType)));

    DiscountService.Pricing pricing = service.priceRental(customer, saw, 3, 1, TODAY);

    assertEquals(29.97, pricing.amount());
    assertTrue(pricing.discounts().isEmpty());
  }

  @Test
  public void testRentalLoyaltyDiscountSkippedWithoutCustomer() {
    Discount loyalty = discount(1, 20, 0, TOOLS, 1, false, false);
    when(discountRepository.findActiveOn(Date.valueOf(TODAY))).thenReturn(List.of(loyalty));

    DiscountService.Pricing pricing = service.priceRental(null, drillType, 1, 2, TODAY);

    assertEquals(49.98, pricing.amount());
    verify(paymentRepository, never()).countToolsRentedSince(anyInt(), any());
  }

  @Test
  public void testCombinableDiscountsWinWhenCheaper() {
    Discount single = discount(1, 20, 0, WORKSHOPS, 1, false, true);
    Discount percent = discount(2, 10, 0, WORKSHOPS, 1, true, true);
    Discount fixed = discount(3, 0, 15, WORKSHOPS, 1, true, true);

    DiscountService.Pricing pricing = service.choose(100, List.of(single, percent, fixed));

    assertEquals(75, pricing.amount());
    assertEquals(List.of(percent, fixed), pricing.discounts());
  }

  @Test
  public void testSingleDiscountWinsWhenCheaper() {
    Discount single = discount(1, 30, 0, WORKSHOPS, 1, false, true);
    Discount percent = discount(2, 10, 0, WORKSHOPS, 1, true, true);
    Discount fixed = discount(3, 0, 15, WORKSHOPS, 1, true, true);

    DiscountService.Pricing pricing = service.choose(100, List.of(single, percent, fixed));

    assertEquals(70, pricing.amount());
    assertEquals(List.of(single), pricing.discounts());
  }

  @Test
  public void testPriceNeverBelowZero() {
    DiscountService.Pricing pricing = service.choose(40, List.of(discount(1, 0, 60, WORKSHOPS, 1, false, true)));

    assertEquals(0, pricing.amount());
  }

  @Test
  public void testPriceRoundedToCents() {
    DiscountService.Pricing pricing = service.choose(49.99, List.of(discount(1, 10, 0, WORKSHOPS, 1, false, true)));

    assertEquals(44.99, pricing.amount());
  }

  // Progress

  @Test
  public void testGetProgress() {
    when(customerService.findCustomer(CUSTOMER)).thenReturn(customer);
    when(discountRepository.findActiveOn(Date.valueOf(TODAY))).thenReturn(List.of(
        discount(1, 10, 0, WORKSHOPS, 2, false, true),
        discount(2, 20, 0, WORKSHOPS, 4, false, true),
        discount(3, 0, 5, TOOLS, 5, false, false)));
    when(certificateRepository.countByHolder_IdAndDateIssuedBetween(eq(3), any(), any())).thenReturn(3L);
    when(paymentRepository.countToolsRentedSince(eq(3), any())).thenReturn(2L);

    List<IncentiveProgressDto> progress = service.getProgress(CUSTOMER);

    assertEquals(3, progress.size());
    assertTrue(progress.get(0).qualified());
    assertEquals(3, progress.get(0).current());
    assertEquals(0, progress.get(0).remaining());
    assertFalse(progress.get(1).qualified());
    assertEquals(1, progress.get(1).remaining());
    assertFalse(progress.get(2).qualified());
    assertEquals(2, progress.get(2).current());
    assertEquals(3, progress.get(2).remaining());
    verify(certificateRepository, times(1)).countByHolder_IdAndDateIssuedBetween(eq(3), any(), any());
  }

  @Test
  public void testGetProgressNotCustomer() {
    when(customerService.findCustomer(MANAGER))
        .thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, "Only customers can perform this action"));

    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.getProgress(MANAGER));

    assertEquals(HttpStatus.FORBIDDEN, e.getStatus());
    verify(discountRepository, never()).findActiveOn(any());
  }
}
