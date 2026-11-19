package ca.mcgill.ecse321.hardwarestoremanagement.service;

import java.sql.Date;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.StreamSupport;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

@Service
public class DiscountService {

  private static final Set<DiscountRuleType> LOYALTY_RULES =
      EnumSet.of(DiscountRuleType.TOOLS_RENTED_IN_LAST_MONTH, DiscountRuleType.WORKSHOPS_ATTENDED_IN_LAST_YEAR);

  /** The price to charge and the discounts that produced it. */
  public record Pricing(double amount, List<Discount> discounts) {
  }

  private final DiscountRepository discountRepository;
  private final EligibleToolTypeRepository eligibleToolTypeRepository;
  private final AppliedDiscountRepository appliedDiscountRepository;
  private final ToolTypeRepository toolTypeRepository;
  private final CertificateRepository certificateRepository;
  private final PaymentRepository paymentRepository;
  private final ManagerService managerService;
  private final CustomerService customerService;
  private final Clock clock;

  public DiscountService(DiscountRepository discountRepository,
      EligibleToolTypeRepository eligibleToolTypeRepository, AppliedDiscountRepository appliedDiscountRepository,
      ToolTypeRepository toolTypeRepository, CertificateRepository certificateRepository,
      PaymentRepository paymentRepository, ManagerService managerService, CustomerService customerService,
      Clock clock) {
    this.discountRepository = discountRepository;
    this.eligibleToolTypeRepository = eligibleToolTypeRepository;
    this.appliedDiscountRepository = appliedDiscountRepository;
    this.toolTypeRepository = toolTypeRepository;
    this.certificateRepository = certificateRepository;
    this.paymentRepository = paymentRepository;
    this.managerService = managerService;
    this.customerService = customerService;
    this.clock = clock;
  }

  @Transactional
  public DiscountResponseDto createDiscount(DiscountRequestDto request, String username) {
    managerService.findManager(username);
    validate(request);
    List<ToolType> toolTypes = findToolTypes(request.eligibleToolTypeIds());
    Discount discount = discountRepository.save(new Discount(request.percentageDiscount(), request.fixedDiscount(),
        request.ruleType(), request.threshold(), request.startDate(), request.endDate(), request.combinable(),
        request.appliesToWorkshop()));
    toolTypes.forEach(type -> eligibleToolTypeRepository.save(new EligibleToolType(discount, type)));
    return toResponse(discount);
  }

  @Transactional(readOnly = true)
  public List<DiscountResponseDto> getDiscounts(String username) {
    managerService.findManager(username);
    return StreamSupport.stream(discountRepository.findAll().spliterator(), false).map(this::toResponse).toList();
  }

  @Transactional(readOnly = true)
  public DiscountResponseDto getDiscount(int id, String username) {
    managerService.findManager(username);
    return toResponse(findDiscount(id));
  }

  /** Changes apply to future purchases only; past payments keep the amount they were charged. */
  @Transactional
  public DiscountResponseDto updateDiscount(int id, DiscountRequestDto request, String username) {
    managerService.findManager(username);
    Discount discount = findDiscount(id);
    validate(request);
    List<ToolType> toolTypes = findToolTypes(request.eligibleToolTypeIds());

    discount.setPercentageDiscount(request.percentageDiscount());
    discount.setFixedDiscount(request.fixedDiscount());
    discount.setRuleType(request.ruleType());
    discount.setThreshold(request.threshold());
    discount.setStartDate(request.startDate());
    discount.setEndDate(request.endDate());
    discount.setCombinable(request.combinable());
    discount.setAppliesToWorkshop(request.appliesToWorkshop());
    discountRepository.save(discount);

    eligibleToolTypeRepository.deleteAll(eligibleToolTypeRepository.findByKey_Discount_Id(id));
    toolTypes.forEach(type -> eligibleToolTypeRepository.save(new EligibleToolType(discount, type)));
    return toResponse(discount);
  }

  /**
   * Deletes an incentive that was never used. One that was used in a payment is ended immediately instead, so
   * payment history keeps its link; the ended incentive is returned.
   */
  @Transactional
  public Optional<DiscountResponseDto> deleteDiscount(int id, String username) {
    managerService.findManager(username);
    Discount discount = findDiscount(id);
    if (appliedDiscountRepository.existsByKey_Discount_Id(id)) {
      Date today = Date.valueOf(LocalDate.now(clock));
      // End dates are excluded, so ending at today stops the discount immediately.
      Date cutoff = discount.getStartDate().after(today) ? discount.getStartDate() : today;
      if (discount.getEndDate().after(cutoff)) {
        discount.setEndDate(cutoff);
        discountRepository.save(discount);
      }
      return Optional.of(toResponse(discount));
    }
    eligibleToolTypeRepository.deleteAll(eligibleToolTypeRepository.findByKey_Discount_Id(id));
    discountRepository.delete(discount);
    return Optional.empty();
  }

  @Transactional(readOnly = true)
  public List<IncentiveProgressDto> getProgress(String username) {
    Customer customer = customerService.findCustomer(username);
    LocalDate today = LocalDate.now(clock);
    Map<DiscountRuleType, Long> activity = new EnumMap<>(DiscountRuleType.class);
    List<IncentiveProgressDto> progress = new ArrayList<>();
    for (Discount discount : activeLoyaltyDiscounts(today)) {
      long current = activity.computeIfAbsent(discount.getRuleType(), rule -> countActivity(customer, rule, today));
      progress.add(new IncentiveProgressDto(discount.getId(), discount.getRuleType(), discount.getAppliesToWorkshop(),
          eligibleToolTypeIds(discount.getId()), discount.getThreshold(), current,
          Math.max(0, discount.getThreshold() - current), current >= discount.getThreshold(),
          discount.getPercentageDiscount(), discount.getFixedDiscount(), discount.getEndDate()));
    }
    return progress;
  }

  /** Runs inside the caller's transaction, e.g. workshop registration. */
  public Pricing priceWorkshop(Customer customer, double price, LocalDate date) {
    List<Discount> eligible = new ArrayList<>();
    for (Discount discount : activeLoyaltyDiscounts(date)) {
      if (discount.getAppliesToWorkshop() && qualifies(customer, discount, date)) {
        eligible.add(discount);
      }
    }
    return choose(price, eligible);
  }

  /**
   * Price of renting {@code quantity} tools of one type for {@code days} days, with the best loyalty and bulk
   * (TOOL_QUANTITY) discounts. The customer may be null, in which case loyalty discounts are skipped.
   */
  public Pricing priceRental(Customer customer, ToolType toolType, int quantity, long days, LocalDate date) {
    double price = toolType.getDailyRate() * quantity * days;
    List<Discount> eligible = new ArrayList<>();
    for (Discount discount : discountRepository.findActiveOn(Date.valueOf(date))) {
      if (discount.getAppliesToWorkshop()) {
        continue;
      }
      List<Integer> limitedTo = eligibleToolTypeIds(discount.getId());
      if (!limitedTo.isEmpty() && !limitedTo.contains(toolType.getId())) {
        continue;
      }
      if (discount.getRuleType() == DiscountRuleType.TOOL_QUANTITY) {
        if (quantity >= discount.getThreshold()) {
          eligible.add(discount);
        }
      } else if (LOYALTY_RULES.contains(discount.getRuleType())
          && customer != null && qualifies(customer, discount, date)) {
        eligible.add(discount);
      }
    }
    return choose(price, eligible);
  }

  /** The best single non-combinable discount, or all combinable ones together, whichever is cheaper. */
  Pricing choose(double price, List<Discount> eligible) {
    List<Discount> best = List.of();
    double bestPrice = price;
    for (Discount discount : eligible) {
      if (!discount.getCombinable()) {
        double discounted = applyAll(price, List.of(discount));
        if (discounted < bestPrice) {
          bestPrice = discounted;
          best = List.of(discount);
        }
      }
    }
    List<Discount> combinable = eligible.stream().filter(Discount::getCombinable).toList();
    if (!combinable.isEmpty()) {
      double discounted = applyAll(price, combinable);
      if (discounted < bestPrice) {
        bestPrice = discounted;
        best = combinable;
      }
    }
    return new Pricing(Math.round(bestPrice * 100) / 100.0, best);
  }

  private static double applyAll(double price, List<Discount> discounts) {
    double result = price;
    for (Discount discount : discounts) {
      result *= 1 - discount.getPercentageDiscount() / 100;
    }
    for (Discount discount : discounts) {
      result -= discount.getFixedDiscount();
    }
    return Math.max(0, result);
  }

  private boolean qualifies(Customer customer, Discount discount, LocalDate date) {
    return countActivity(customer, discount.getRuleType(), date) >= discount.getThreshold();
  }

  private long countActivity(Customer customer, DiscountRuleType rule, LocalDate today) {
    return switch (rule) {
      case WORKSHOPS_ATTENDED_IN_LAST_YEAR -> certificateRepository.countByHolder_IdAndDateIssuedBetween(
          customer.getId(), Date.valueOf(today.minusDays(365)), Date.valueOf(today));
      case TOOLS_RENTED_IN_LAST_MONTH ->
          paymentRepository.countToolsRentedSince(customer.getId(), Date.valueOf(today.minusDays(30)));
      default -> 0;
    };
  }

  private List<Discount> activeLoyaltyDiscounts(LocalDate date) {
    return discountRepository.findActiveOn(Date.valueOf(date)).stream()
        .filter(discount -> LOYALTY_RULES.contains(discount.getRuleType()))
        .toList();
  }

  private void validate(DiscountRequestDto request) {
    List<String> errors = new ArrayList<>();
    validateRuleType(request, errors);
    validateAmount(request.percentageDiscount(), request.fixedDiscount(), errors);
    if (!Double.isFinite(request.threshold()) || request.threshold() < 1) {
      errors.add("Threshold must be at least 1");
    }
    if (request.startDate() == null || request.endDate() == null) {
      errors.add("Start and end dates are required");
    } else if (!request.startDate().before(request.endDate())) {
      errors.add("Start date must be before end date");
    }
    if (request.appliesToWorkshop() && request.eligibleToolTypeIds() != null
        && !request.eligibleToolTypeIds().isEmpty()) {
      errors.add("Eligible tool types only apply to rental discounts");
    }
    if (!errors.isEmpty()) {
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, errors);
    }
  }

  private static void validateRuleType(DiscountRequestDto request, List<String> errors) {
    if (request.ruleType() == null) {
      errors.add("Rule type is required");
    } else if (request.ruleType() == DiscountRuleType.TOOL_QUANTITY) {
      if (request.appliesToWorkshop()) {
        errors.add("Tool quantity discounts only apply to rentals");
      }
    } else if (!LOYALTY_RULES.contains(request.ruleType())) {
      errors.add("Rule type must be TOOL_QUANTITY, TOOLS_RENTED_IN_LAST_MONTH or WORKSHOPS_ATTENDED_IN_LAST_YEAR");
    }
  }

  private static void validateAmount(double percentage, double fixed, List<String> errors) {
    if (!Double.isFinite(percentage) || percentage < 0 || percentage > 100) {
      errors.add("Percentage discount must be between 0 and 100");
    } else if (!Double.isFinite(fixed) || fixed < 0) {
      errors.add("Fixed discount cannot be negative");
    } else if ((percentage > 0) == (fixed > 0)) {
      errors.add("Exactly one of percentageDiscount or fixedDiscount must be set");
    }
  }

  private List<ToolType> findToolTypes(List<Integer> ids) {
    if (ids == null) {
      return List.of();
    }
    List<ToolType> toolTypes = new ArrayList<>();
    for (Integer id : new LinkedHashSet<>(ids)) {
      ToolType toolType = id == null ? null : toolTypeRepository.findToolTypeById(id);
      if (toolType == null) {
        throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Tool type " + id + " not found");
      }
      toolTypes.add(toolType);
    }
    return toolTypes;
  }

  private Discount findDiscount(int id) {
    Discount discount = discountRepository.findDiscountById(id);
    if (discount == null) {
      throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Discount " + id + " not found");
    }
    return discount;
  }

  private List<Integer> eligibleToolTypeIds(int discountId) {
    return eligibleToolTypeRepository.findByKey_Discount_Id(discountId).stream()
        .map(eligible -> eligible.getToolType().getId())
        .toList();
  }

  private DiscountResponseDto toResponse(Discount discount) {
    return new DiscountResponseDto(discount, eligibleToolTypeIds(discount.getId()));
  }
}
