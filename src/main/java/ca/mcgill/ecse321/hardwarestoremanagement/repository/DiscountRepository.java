package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;

public interface DiscountRepository extends CrudRepository<Discount, Integer> {

    /** Finds the discount by ID, or returns null if not found. */
    Discount findDiscountById(int id);

}
