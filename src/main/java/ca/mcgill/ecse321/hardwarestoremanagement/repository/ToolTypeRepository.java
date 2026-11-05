package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;

public interface ToolTypeRepository extends CrudRepository<ToolType, Integer> {

    /** Finds the tool type by ID, or returns null if not found. */
    ToolType findToolTypeById(int id);

    boolean existsByNameIgnoreCase(String name);
}
