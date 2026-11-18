package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.sql.Date;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Certificate;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;

public interface CertificateRepository extends CrudRepository<Certificate, Integer> {

    /** Finds the certificate by ID, or returns null if not found. */
    Certificate findCertificateById(int id);

    boolean existsByCertifiedFor(ToolType type);

    boolean existsByEarnedFrom(Workshop workshop);
    long countByHolder_IdAndDateIssuedBetween(int holderId, Date from, Date to);

}
