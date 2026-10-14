package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.EligibleToolType;

public interface EligibleToolTypeRepository extends CrudRepository<EligibleToolType, EligibleToolType.Key> {

    EligibleToolType findEligibleToolTypeByKey(EligibleToolType.Key key);

}
