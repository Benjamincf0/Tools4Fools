package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;

public interface ToolRepository extends CrudRepository<Tool, Integer> {

    Tool findToolById(int id);

}
