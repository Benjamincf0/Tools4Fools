package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;

public interface PaymentRepository extends CrudRepository<Payment, Integer> {

    Payment findPaymentById(int id);

}
