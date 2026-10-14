package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;

public interface ToolNoteRepository extends CrudRepository<ToolNote, Integer> {

    ToolNote findToolNoteById(int id);

}
