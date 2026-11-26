package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.util.List;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;

public interface RentalRepository extends CrudRepository<Rental, Integer> {

    /** Finds the rental by ID, or returns null if not found. */
    Rental findRentalById(int id);

    /** Rentals waiting for pickup, earliest start first. */
    List<Rental> findByDatePickedUpIsNullAndDateReturnedIsNullOrderByStartDateAsc();

    /** Rentals currently out, due back soonest first. */
    List<Rental> findByDatePickedUpIsNotNullAndDateReturnedIsNullOrderByEndDateAsc();

    /** Returned rentals, most recent first. */
    List<Rental> findByDateReturnedIsNotNullOrderByDateReturnedDesc();

}
