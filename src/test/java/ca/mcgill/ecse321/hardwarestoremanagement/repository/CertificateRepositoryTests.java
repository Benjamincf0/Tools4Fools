package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Certificate;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Date;
import java.sql.Time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class CertificateRepositoryTests {

  @Autowired
  private CertificateRepository repository;

  @Autowired
  private CustomerRepository customerRepository;

  @Autowired
  private WorkshopRepository workshopRepository;

  @Autowired
  private EmployeeRepository employeeRepository;

  @Autowired
  private ToolTypeRepository toolTypeRepository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    repository.deleteAll();
    customerRepository.deleteAll();
    workshopRepository.deleteAll();
    employeeRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  @Test
  public void testCreateAndReadCertificate() {
    // Arrange
    ToolType drillType = toolTypeRepository.save(
      new ToolType("Drill", 24.99, true)
    );

    Employee employee = employeeRepository.save(new Employee());

    Workshop workshop = workshopRepository.save(
      new Workshop(
        Date.valueOf("2026-10-10"),
        Date.valueOf("2026-10-10"),
        Time.valueOf("10:00:00"),
        Time.valueOf("12:00:00"),
        12,
        49.99,
        employee
      )
    );

    Customer customer = customerRepository.save(new Customer());

    Certificate certificate = new Certificate(
      Date.valueOf("2026-10-10"),
      customer,
      drillType,
      workshop
    );

    // Act
    certificate = repository.save(certificate);

    Certificate certificateFromDB = repository.findCertificateById(certificate.getId());

    // Assert
    assertNotNull(certificate);
    assertNotNull(certificateFromDB);
    assertNotNull(certificateFromDB.getHolder());
    assertNotNull(certificateFromDB.getCertifiedFor());
    assertNotNull(certificateFromDB.getEarnedFrom());

    assertEquals(certificate.getId(), certificateFromDB.getId());
    assertEquals(Date.valueOf("2026-10-10"), certificateFromDB.getDateIssued());

    assertEquals(customer.getId(), certificateFromDB.getHolder().getId());
    assertEquals(drillType.getId(), certificateFromDB.getCertifiedFor().getId());
    assertEquals(workshop.getId(), certificateFromDB.getEarnedFrom().getId());
  }
}
