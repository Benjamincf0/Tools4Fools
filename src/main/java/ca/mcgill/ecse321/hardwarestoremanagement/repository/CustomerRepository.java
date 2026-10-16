package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;

public interface CustomerRepository extends CrudRepository<Customer, Integer> {

    /** Finds the customer by ID, or returns null if not found. */
    Customer findCustomerById(int id);

}
