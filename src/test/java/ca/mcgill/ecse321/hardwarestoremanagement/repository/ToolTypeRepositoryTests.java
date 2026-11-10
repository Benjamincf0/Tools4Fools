package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class ToolTypeRepositoryTests {

  @Autowired
  private ToolTypeRepository repository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    repository.deleteAll();
  }

  @Test
  public void testCreateAndReadToolType() {
    // Arrange
    ToolType drill = new ToolType("Drill", 24.99, true);

    // Act
    drill = repository.save(drill);

    ToolType drillFromDB = repository.findToolTypeById(drill.getId());

    // Assert
    assertNotNull(drill);
    assertNotNull(drillFromDB);

    assertEquals(drill.getId(), drillFromDB.getId());
    assertEquals("Drill", drillFromDB.getName());
    assertEquals(24.99, drillFromDB.getDailyRate());
    assertEquals(true, drillFromDB.getRequiresCertification());
  }
}
