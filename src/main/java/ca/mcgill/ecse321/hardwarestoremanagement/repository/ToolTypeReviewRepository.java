package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolTypeReview;

public interface ToolTypeReviewRepository extends CrudRepository<ToolTypeReview, Integer> {

    /** The tool type's reviews, newest first. */
    List<ToolTypeReview> findByToolTypeIdOrderByDateDescIdDesc(int toolTypeId);

    /** The customer's review of the tool type, or null if they have none. */
    ToolTypeReview findByToolTypeIdAndAuthorId(int toolTypeId, int authorId);

    @Modifying
    @Transactional
    @Query("DELETE FROM ToolTypeReview r WHERE r.toolType = :toolType")
    void deleteByToolType(@Param("toolType") ToolType toolType);
}
