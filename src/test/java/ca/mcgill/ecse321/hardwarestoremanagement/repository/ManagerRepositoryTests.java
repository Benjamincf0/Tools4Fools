package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Manager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class ManagerRepositoryTests {

  @Autowired
  private ManagerRepository managerRepository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    managerRepository.deleteAll();
  }

  @Test
  public void testCreateManager() {
    // Arrange
    Manager manager = new Manager();
    manager = managerRepository.save(manager);

    // Read from database
    Manager managerFromDB = managerRepository.findManagerById(manager.getId());

    // Assertions
    assertNotNull(managerFromDB);

    // Id is auto-generated and PK, so it doesn't make sense to test changing it
    // Association to manager is tested in AccountRepositoryTests.java
  }
}