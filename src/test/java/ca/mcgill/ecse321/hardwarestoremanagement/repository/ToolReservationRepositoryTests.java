package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.sql.Date;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
public class ToolReservationRepositoryTests {

  @Autowired
  private ToolReservationRepository repository;

  @Autowired
  private RentalRepository rentalRepository;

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
    rentalRepository.deleteAll();
    toolNoteRepository.deleteAll();
    toolRepository.deleteAll();
    employeeRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  @Test
  public void testCreateAndReadToolReservation() {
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

    Rental rental = rentalRepository.save(
      new Rental(
        Date.valueOf("2026-10-01"),
        Date.valueOf("2026-10-05"),
        note,
        Date.valueOf("2026-10-01"),
        Date.valueOf("2026-10-04")
      )
    );

    ToolReservation reservation = new ToolReservation(drill, rental);

    // Act
    reservation = repository.save(reservation);

    ToolReservation reservationFromDB =
      repository.findToolReservationByKey(reservation.getKey());

    // Assert
    assertNotNull(reservation);
    assertNotNull(reservationFromDB);
    assertNotNull(reservationFromDB.getReservedFor());
    assertNotNull(reservationFromDB.getReserves());

    assertEquals(
      drill.getId(),
      reservationFromDB.getReservedFor().getId()
    );

    assertEquals(
      rental.getId(),
      reservationFromDB.getReserves().getId()
    );
  }
}
