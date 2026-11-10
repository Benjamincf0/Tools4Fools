package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.util.List;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;
import org.springframework.data.repository.CrudRepository;

public interface WorkshopRepository extends CrudRepository<Workshop, Integer> {

  /** Finds the workshop by ID, or returns null if not found. */
  Workshop findWorkshopById(int id);

  /** Serializes registration for a workshop to prevent overselling its last seat. */
  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query("select w from Workshop w where w.id = :id")
  Workshop findForRegistration(@org.springframework.data.repository.query.Param("id") int id);

  boolean existsByTeaches(ToolType type);

  List<Workshop> findByTeacher(Employee teacher);
}
