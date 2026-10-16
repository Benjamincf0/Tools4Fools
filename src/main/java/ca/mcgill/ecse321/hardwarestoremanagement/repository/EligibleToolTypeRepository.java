package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.EligibleToolType;

public interface EligibleToolTypeRepository extends CrudRepository<EligibleToolType, EligibleToolType.Key> {

    /** Finds the eligible tool type by its key, or returns null if not found. */
    EligibleToolType findEligibleToolTypeByKey(EligibleToolType.Key key);

}
