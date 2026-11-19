package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.sql.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Service;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
public class ToolReservationRepositoryTests {

  @Autowired
  private ToolReservationRepository repository;

  @Autowired
  private RentalRepository rentalRepository;

  @Autowired
  private ToolRepository toolRepository;

  @Autowired
  private ToolTypeRepository toolTypeRepository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    repository.deleteAll();
    rentalRepository.deleteAll();
    toolRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  @Test
  public void testCreateAndReadToolReservation() {
    // Arrange
    ToolType drillType = toolTypeRepository.save(
      new ToolType("Drill", 24.99, true)
    );

    Tool drill = toolRepository.save(
      new Tool("001DRILL", Tool.ToolStatus.IN_CIRCULATION, ToolCondition.NEW, drillType)
    );

    Rental rental = rentalRepository.save(
      new Rental(
        Date.valueOf("2026-10-01"),
        Date.valueOf("2026-10-05"),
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

  /** Saves a rental covering the given ISO dates. */
  private Rental saveRental(String start, String end) {
    return rentalRepository.save(
      new Rental(Date.valueOf(start), Date.valueOf(end), Date.valueOf(start), Date.valueOf(end))
    );
  }

  @Test
  public void testFindServicesByToolId() {
    // Arrange: the drill is reserved by two rentals, the saw by a third
    ToolType type = toolTypeRepository.save(new ToolType("Power tool", 24.99, true));
    Tool drill = toolRepository.save(
      new Tool("001DRILL", Tool.ToolStatus.IN_CIRCULATION, ToolCondition.NEW, type)
    );
    Tool saw = toolRepository.save(
      new Tool("002SAW", Tool.ToolStatus.IN_CIRCULATION, ToolCondition.NEW, type)
    );
    Rental rental1 = saveRental("2026-10-01", "2026-10-05");
    Rental rental2 = saveRental("2026-10-10", "2026-10-15");
    Rental rental3 = saveRental("2026-10-20", "2026-10-25");
    repository.save(new ToolReservation(drill, rental1));
    repository.save(new ToolReservation(drill, rental2));
    repository.save(new ToolReservation(saw, rental3));

    // Act
    List<Service> services = repository.findServicesByToolId(drill.getId());

    // Assert: exactly the drill's two services (the query has no ORDER BY, so compare as a set)
    assertEquals(2, services.size());
    assertEquals(
      Set.of(rental1.getId(), rental2.getId()),
      services.stream().map(Service::getId).collect(Collectors.toSet())
    );
  }

  @Test
  public void testFindServicesByToolIdNoReservations() {
    // Arrange: a tool that no service has reserved
    ToolType type = toolTypeRepository.save(new ToolType("Power tool", 24.99, true));
    Tool drill = toolRepository.save(
      new Tool("001DRILL", Tool.ToolStatus.IN_CIRCULATION, ToolCondition.NEW, type)
    );

    // Act
    List<Service> services = repository.findServicesByToolId(drill.getId());

    // Assert
    assertTrue(services.isEmpty());
  }
}