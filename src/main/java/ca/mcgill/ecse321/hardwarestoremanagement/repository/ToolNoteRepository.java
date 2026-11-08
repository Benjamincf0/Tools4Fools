package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.util.List;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;

public interface ToolNoteRepository extends CrudRepository<ToolNote, Integer> {

    /** Finds the tool note by ID, or returns null if not found. */
    ToolNote findToolNoteById(int id);

    List<ToolNote> findByToolId(int toolId);

    boolean existsByTool(Tool tool);

}
