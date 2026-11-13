package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.sql.Date;
import java.util.List;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount.DiscountRuleType;

public record IncentiveProgressDto(
    int discountId,
    DiscountRuleType ruleType,
    boolean appliesToWorkshop,
    List<Integer> eligibleToolTypeIds,
    double threshold,
    long current,
    double remaining,
    boolean qualified,
    double percentageDiscount,
    double fixedDiscount,
    Date endDate) {
}
