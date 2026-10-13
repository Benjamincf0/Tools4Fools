package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.AppliedDiscount;

public interface AppliedDiscountRepository extends CrudRepository<AppliedDiscount, AppliedDiscount.Key> {

    AppliedDiscount findAppliedDiscountByKey(AppliedDiscount.Key key);

}
