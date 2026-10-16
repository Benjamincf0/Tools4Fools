package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;

public interface ToolRepository extends CrudRepository<Tool, Integer> {

    /** Finds the tool by ID, or returns null if not found. */
    Tool findToolById(int id);

}
