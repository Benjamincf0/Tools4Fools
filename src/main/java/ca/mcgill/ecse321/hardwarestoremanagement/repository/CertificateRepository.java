package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Certificate;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;

public interface CertificateRepository extends CrudRepository<Certificate, Integer> {

    /** Finds the certificate by ID, or returns null if not found. */
    Certificate findCertificateById(int id);

    boolean existsByCertifiedFor(ToolType type);

}
