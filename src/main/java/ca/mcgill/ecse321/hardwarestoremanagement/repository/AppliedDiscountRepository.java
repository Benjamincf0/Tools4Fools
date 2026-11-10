package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.AppliedDiscount;

public interface AppliedDiscountRepository extends CrudRepository<AppliedDiscount, AppliedDiscount.Key> {

    /** Finds the applied discount by its key, or returns null if not found. */
    AppliedDiscount findAppliedDiscountByKey(AppliedDiscount.Key key);

    boolean existsByKey_Discount_Id(int discountId);

}
