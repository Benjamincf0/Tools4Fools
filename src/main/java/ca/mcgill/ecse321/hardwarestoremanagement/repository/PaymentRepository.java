package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.sql.Date;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import java.util.List;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Service;

public interface PaymentRepository extends CrudRepository<Payment, Integer> {

    /** Finds the payment by ID, or returns null if not found. */
    Payment findPaymentById(int id);

    boolean existsByService(Service service);

    List<Payment> findByService(Service service);
    /** Counts the tools reserved by rentals the customer paid for on or after the given date. */
    @Query("""
        SELECT COUNT(tr) FROM ToolReservation tr
        WHERE tr.key.reserves.id IN (
          SELECT r.id FROM Payment p JOIN Rental r ON r.id = p.service.id
          WHERE p.customer.id = :customerId AND p.date >= :since)""")
    long countToolsRentedSince(@Param("customerId") int customerId, @Param("since") Date since);

    @Query("SELECT p.customer.id FROM Payment p WHERE p.service.id = :serviceId")
    List<Integer> findCustomerIdsByServiceId(@Param("serviceId") int serviceId);

}
