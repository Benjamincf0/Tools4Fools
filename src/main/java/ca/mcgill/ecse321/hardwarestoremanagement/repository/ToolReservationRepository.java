package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;

public interface ToolReservationRepository extends CrudRepository<ToolReservation, ToolReservation.Key> {

    ToolReservation findToolReservationByKey(ToolReservation.Key key);

}
