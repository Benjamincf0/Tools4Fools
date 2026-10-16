package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;

public interface RentalRepository extends CrudRepository<Rental, Integer> {

    /** Finds the rental by ID, or returns null if not found. */
    Rental findRentalById(int id);

}
