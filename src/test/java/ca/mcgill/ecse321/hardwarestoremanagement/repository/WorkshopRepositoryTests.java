package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.sql.Date;
import java.sql.Time;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
public class WorkshopRepositoryTests {

  @Autowired
  private WorkshopRepository repository;

  @Autowired
  private ToolNoteRepository toolNoteRepository;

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
    toolNoteRepository.deleteAll();
    toolRepository.deleteAll();
    employeeRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  @Test
  public void testCreateAndReadWorkshop() {
    // Arrange
    ToolType drillType = toolTypeRepository.save(
      new ToolType("Drill", 24.99, true)
    );

    Tool drill = toolRepository.save(
      new Tool("001DRILL", Tool.ToolStatus.IN_CIRCULATION, drillType)
    );

    Employee employee = employeeRepository.save(new Employee());

    ToolNote note = toolNoteRepository.save(
      new ToolNote(
        Date.valueOf("2026-10-10"),
        "Drill used during workshop with no issues",
        drill,
        employee
      )
    );

    Workshop workshop = new Workshop(
      Date.valueOf("2026-10-10"),
      Date.valueOf("2026-10-10"),
      note,
      Time.valueOf("10:00:00"),
      Time.valueOf("12:00:00"),
      12,
      49.99,
      employee
    );

    // Act
    workshop = repository.save(workshop);

    Workshop workshopFromDB = repository.findWorkshopById(workshop.getId());

    // Assert
    assertNotNull(workshop);
    assertNotNull(workshopFromDB);
    assertNotNull(workshopFromDB.getToolNote());
    assertNotNull(workshopFromDB.getTeacher());

    assertEquals(workshop.getId(), workshopFromDB.getId());
    assertEquals(Date.valueOf("2026-10-10"), workshopFromDB.getStartDate());
    assertEquals(Date.valueOf("2026-10-10"), workshopFromDB.getEndDate());
    assertEquals(Time.valueOf("10:00:00"), workshopFromDB.getStartTime());
    assertEquals(Time.valueOf("12:00:00"), workshopFromDB.getEndTime());
    assertEquals(12, workshopFromDB.getCapacity());
    assertEquals(49.99, workshopFromDB.getPrice());

    assertEquals(note.getId(), workshopFromDB.getToolNote().getId());
    assertEquals(employee.getId(), workshopFromDB.getTeacher().getId());
  }
}