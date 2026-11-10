package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.util.List;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.EligibleToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;

public interface EligibleToolTypeRepository extends CrudRepository<EligibleToolType, EligibleToolType.Key> {

    /** Finds the eligible tool type by its key, or returns null if not found. */
    EligibleToolType findEligibleToolTypeByKey(EligibleToolType.Key key);

    boolean existsByKey_ToolType(ToolType type);

    List<EligibleToolType> findByKey_Discount_Id(int discountId);

}
