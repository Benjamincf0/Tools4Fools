package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.sql.Date;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class ToolNoteRepositoryTests {

  @Autowired
  private ToolNoteRepository repository;

  @Autowired
  private ToolRepository toolRepository;

  @Autowired
  private ToolTypeRepository toolTypeRepository;

  @Autowired
  private EmployeeRepository employeeRepository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    repository.deleteAll();
    toolRepository.deleteAll();
    employeeRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  @Test
  public void testCreateAndReadToolNote() {
    // Arrange
    ToolType drillType = toolTypeRepository.save(
      new ToolType("Drill", 24.99, true)
    );

    Tool drill = toolRepository.save(
      new Tool("001DRILL", Tool.ToolStatus.IN_CIRCULATION, ToolCondition.NEW, drillType)
    );

    Employee employee = employeeRepository.save(new Employee());

    ToolNote note = new ToolNote(
      Date.valueOf("2026-10-13"),
      "Returned in good condition",
      ToolCondition.GOOD,
      drill,
      employee
    );

    // Act
    note = repository.save(note);

    ToolNote noteFromDB = repository.findToolNoteById(note.getId());

    // Assert
    assertNotNull(note);
    assertNotNull(noteFromDB);
    assertNotNull(noteFromDB.getTool());
    assertNotNull(noteFromDB.getAuthor());

    assertEquals(note.getId(), noteFromDB.getId());
    assertEquals(Date.valueOf("2026-10-13"), noteFromDB.getDate());
    assertEquals("Returned in good condition", noteFromDB.getContents());
    assertEquals(ToolCondition.GOOD, noteFromDB.getConditionObserved());

    assertEquals(drill.getId(), noteFromDB.getTool().getId());
    assertEquals("001DRILL", noteFromDB.getTool().getSerialNumber());

    assertEquals(employee.getId(), noteFromDB.getAuthor().getId());
  }
}
