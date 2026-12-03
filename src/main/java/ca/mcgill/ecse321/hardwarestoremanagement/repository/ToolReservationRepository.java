package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Service;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;

public interface ToolReservationRepository extends CrudRepository<ToolReservation, ToolReservation.Key> {

    /** Finds the tool reservation by its key, or returns null if not found. */
    ToolReservation findToolReservationByKey(ToolReservation.Key key);

    List<ToolReservation> findByKeyReservesId(int serviceId);

    @Query("""
        SELECT COUNT(tr) > 0 FROM ToolReservation tr
        JOIN Rental r ON r.id = tr.key.reserves.id
        WHERE tr.key.reservedFor.id = :toolId
          AND r.id <> :rentalId
          AND r.datePickedUp IS NOT NULL
          AND r.dateReturned IS NULL""")
    boolean isCheckedOutByAnotherRental(@Param("toolId") int toolId, @Param("rentalId") int rentalId);

    @Query("SELECT DISTINCT tr.key.reserves FROM ToolReservation tr WHERE tr.key.reservedFor.id = :toolId")
    List<Service> findServicesByToolId(@Param("toolId") int toolId);

    /** Whether the customer picked up a paid, unrefunded rental that included a tool of this type. */
    @Query("""
        SELECT COUNT(tr) > 0 FROM ToolReservation tr
        JOIN Rental r ON r.id = tr.key.reserves.id
        JOIN Payment p ON p.service.id = r.id
        WHERE p.customer.id = :customerId
          AND p.refunded = false
          AND r.datePickedUp IS NOT NULL
          AND tr.key.reservedFor.type.id = :toolTypeId""")
    boolean hasCustomerRentedToolType(@Param("customerId") int customerId, @Param("toolTypeId") int toolTypeId);

    boolean existsByKey_ReservedFor(Tool tool);

    boolean existsByKey_Reserves(Service service);

}
