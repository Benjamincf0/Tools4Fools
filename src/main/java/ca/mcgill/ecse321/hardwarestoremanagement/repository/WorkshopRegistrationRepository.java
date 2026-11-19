package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.WorkshopRegistration;
import org.springframework.data.repository.CrudRepository;

public interface WorkshopRegistrationRepository
    extends CrudRepository<WorkshopRegistration, Integer> {
  long countByWorkshopId(int workshopId);

  boolean existsByCustomerIdAndWorkshopId(int customerId, int workshopId);

  WorkshopRegistration findWorkshopRegistrationById(int id);

  boolean existsByCustomer_IdAndWorkshop_Teaches_IdAndCompletedAtIsNotNull(
      int customerId, int toolTypeId);
}
