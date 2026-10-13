package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;

public interface WorkshopRepository extends CrudRepository<Workshop, Integer> {

    Workshop findWorkshopById(int id);

}
