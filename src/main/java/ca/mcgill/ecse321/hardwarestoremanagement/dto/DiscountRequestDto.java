package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.sql.Date;
import java.util.List;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount.DiscountRuleType;

public record DiscountRequestDto(
    double percentageDiscount,
    double fixedDiscount,
    DiscountRuleType ruleType,
    double threshold,
    Date startDate,
    Date endDate,
    boolean combinable,
    boolean appliesToWorkshop,
    List<Integer> eligibleToolTypeIds) {
}
