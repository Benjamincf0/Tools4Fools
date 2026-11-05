package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;

public interface WorkshopRepository extends CrudRepository<Workshop, Integer> {

    /** Finds the workshop by ID, or returns null if not found. */
    Workshop findWorkshopById(int id);

    boolean existsByTeaches(ToolType type);

}
