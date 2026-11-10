package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.sql.Date;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;

public interface DiscountRepository extends CrudRepository<Discount, Integer> {

    /** Finds the discount by ID, or returns null if not found. */
    Discount findDiscountById(int id);

    @Query("SELECT d FROM Discount d WHERE d.startDate <= :date AND d.endDate >= :date")
    List<Discount> findActiveOn(@Param("date") Date date);

}
