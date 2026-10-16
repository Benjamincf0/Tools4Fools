package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Manager;

public interface ManagerRepository extends CrudRepository<Manager, Integer> {

    /** Finds the manager by ID, or returns null if not found. */
    Manager findManagerById(int id);

}
