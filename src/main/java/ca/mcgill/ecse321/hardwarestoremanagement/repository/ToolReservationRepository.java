package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;

public interface ToolReservationRepository extends CrudRepository<ToolReservation, ToolReservation.Key> {

    /** Finds the tool reservation by its key, or returns null if not found. */
    ToolReservation findToolReservationByKey(ToolReservation.Key key);

    boolean existsByKey_ReservedFor(Tool tool);

}
