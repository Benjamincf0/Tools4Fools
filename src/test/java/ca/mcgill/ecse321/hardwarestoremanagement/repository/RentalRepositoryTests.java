package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.sql.Date;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
  public void testCreateAndReadRental() {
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
        Date.valueOf("2026-10-01"),
        "Tool rented in good condition",
        drill,
        employee
      )
    );

    Rental rental = new Rental(
      Date.valueOf("2026-10-01"),
      Date.valueOf("2026-10-05"),
      note,
      Date.valueOf("2026-10-01"),
      Date.valueOf("2026-10-04")
    );

    // Act
    rental = repository.save(rental);

    Rental rentalFromDB = repository.findRentalById(rental.getId());

    // Assert
    assertNotNull(rental);
    assertNotNull(rentalFromDB);
    assertNotNull(rentalFromDB.getToolNote());

    assertEquals(rental.getId(), rentalFromDB.getId());
    assertEquals(Date.valueOf("2026-10-01"), rentalFromDB.getStartDate());
    assertEquals(Date.valueOf("2026-10-05"), rentalFromDB.getEndDate());
    assertEquals(Date.valueOf("2026-10-01"), rentalFromDB.getDatePickedUp());
    assertEquals(Date.valueOf("2026-10-04"), rentalFromDB.getDateReturned());

    assertEquals(note.getId(), rentalFromDB.getToolNote().getId());
    assertEquals(
      "Tool rented in good condition",
      rentalFromDB.getToolNote().getContents()
    );
  }
}