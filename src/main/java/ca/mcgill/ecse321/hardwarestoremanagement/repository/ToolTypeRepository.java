package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;

public interface ToolTypeRepository extends CrudRepository<ToolType, Integer> {

    ToolType findToolTypeById(int id);

}
