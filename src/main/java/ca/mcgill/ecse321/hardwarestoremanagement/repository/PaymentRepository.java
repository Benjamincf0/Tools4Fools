package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Service;

public interface PaymentRepository extends CrudRepository<Payment, Integer> {

    /** Finds the payment by ID, or returns null if not found. */
    Payment findPaymentById(int id);

    boolean existsByService(Service service);

}
