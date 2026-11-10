package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.sql.Date;

import org.springframework.transaction.annotation.Transactional;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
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
public class RentalRepositoryTests {

  @Autowired
  private RentalRepository repository;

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
  @Transactional
  public void testCreateAndReadRental() {
    // Arrange
    ToolType drillType = toolTypeRepository.save(
      new ToolType("Drill", 24.99, true)
    );

    Tool drill = toolRepository.save(
      new Tool("001DRILL", Tool.ToolStatus.IN_CIRCULATION, ToolCondition.NEW, drillType)
    );

    Employee employee = employeeRepository.save(new Employee());

    ToolNote note = toolNoteRepository.save(
      new ToolNote(
        Date.valueOf("2026-10-01"),
        "Tool rented in good condition",
        ToolCondition.GOOD,
        drill,
        employee
      )
    );

    Rental rental = new Rental(
      Date.valueOf("2026-10-01"),
      Date.valueOf("2026-10-05"),
      Date.valueOf("2026-10-01"),
      Date.valueOf("2026-10-04")
    );

    rental.addToolNote(note);

    // Act
    rental = repository.save(rental);

    Rental rentalFromDB = repository.findRentalById(rental.getId());

    // Assert
    assertNotNull(rental);
    assertNotNull(rentalFromDB);

    assertEquals(rental.getId(), rentalFromDB.getId());
    assertEquals(Date.valueOf("2026-10-01"), rentalFromDB.getStartDate());
    assertEquals(Date.valueOf("2026-10-05"), rentalFromDB.getEndDate());
    assertEquals(Date.valueOf("2026-10-01"), rentalFromDB.getDatePickedUp());
    assertEquals(Date.valueOf("2026-10-04"), rentalFromDB.getDateReturned());

    assertEquals(1, rentalFromDB.numberOfToolNotes());
    assertEquals(note.getId(), rentalFromDB.getToolNote(0).getId());
    assertEquals(
      "Tool rented in good condition",
      rentalFromDB.getToolNote(0).getContents()
    );
  }
}