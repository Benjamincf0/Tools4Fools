package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;

public interface ToolRepository extends CrudRepository<Tool, Integer> {

    boolean existsBySerialNumber(String serialNumber);

    boolean existsByType(ToolType type);

    /** Finds the tool by ID, or returns null if not found. */
    Tool findToolById(int id);

    /** Tools with any of the given statuses, oldest first. */
    List<Tool> findByStatusInOrderByIdAsc(Collection<ToolStatus> statuses);
}
