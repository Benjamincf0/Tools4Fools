package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.sql.Date;
import java.util.List;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount.DiscountRuleType;

public record DiscountResponseDto(
    int id,
    double percentageDiscount,
    double fixedDiscount,
    DiscountRuleType ruleType,
    double threshold,
    Date startDate,
    Date endDate,
    boolean combinable,
    boolean appliesToWorkshop,
    List<Integer> eligibleToolTypeIds) {

  public DiscountResponseDto(Discount d, List<Integer> eligibleToolTypeIds) {
    this(d.getId(), d.getPercentageDiscount(), d.getFixedDiscount(), d.getRuleType(), d.getThreshold(),
        d.getStartDate(), d.getEndDate(), d.getCombinable(), d.getAppliesToWorkshop(), eligibleToolTypeIds);
  }
}
