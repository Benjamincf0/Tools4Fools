package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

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
    assertNull(drillFromDB.getDescription());
  }

  @Test
  public void testLongDescriptionKeepsNewlines() {
    // Arrange: longer than a default 255-character column
    String description = "Cordless drill.\n\n" + "Includes two batteries.\n".repeat(20);
    ToolType drill = new ToolType("Drill", 24.99, true);
    drill.setDescription(description);

    // Act
    drill = repository.save(drill);

    // Assert
    assertEquals(description, repository.findToolTypeById(drill.getId()).getDescription());
  }
}
