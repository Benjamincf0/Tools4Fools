package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class ToolRepositoryTests {

  @Autowired
  private ToolRepository repository;

  @Autowired
  private ToolTypeRepository toolTypeRepository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    repository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  @Test
  public void testCreateAndReadTool() {
    // Arrange
    ToolType drillType = toolTypeRepository.save(new ToolType(
      "Drill",
      24.99,
      true
    ));

    Tool drill = new Tool(
      "001DRILL",
      Tool.ToolStatus.IN_CIRCULATION,
      ToolCondition.NEW,
      drillType
    );

    // Act
    drill = repository.save(drill);

    Tool drillFromDB = repository.findToolById(drill.getId());

    // Assert
    assertNotNull(drill);
    assertNotNull(drillFromDB);
    assertNotNull(drillFromDB.getType());

    assertEquals(drill.getId(), drillFromDB.getId());
    assertEquals("001DRILL", drillFromDB.getSerialNumber());
    assertEquals(Tool.ToolStatus.IN_CIRCULATION, drillFromDB.getStatus());
    assertEquals(ToolCondition.NEW, drillFromDB.getCondition());

    assertEquals(drillType.getId(), drillFromDB.getType().getId());
    assertEquals("Drill", drillFromDB.getType().getName());
  }
}
