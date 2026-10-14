package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;

public interface RentalRepository extends CrudRepository<Rental, Integer> {

    Rental findRentalById(int id);

}
