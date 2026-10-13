package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;

public interface DiscountRepository extends CrudRepository<Discount, Integer> {

    Discount findDiscountById(int id);

}
