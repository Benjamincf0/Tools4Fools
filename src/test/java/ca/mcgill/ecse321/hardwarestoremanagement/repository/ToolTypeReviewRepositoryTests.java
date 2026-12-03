package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Date;
import java.sql.Time;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolTypeReview;

@SpringBootTest
public class ToolTypeReviewRepositoryTests {

  @Autowired
  private ToolTypeReviewRepository repository;
  @Autowired
  private ToolTypeRepository toolTypeRepository;
  @Autowired
  private CustomerRepository customerRepository;
  @Autowired
  private ToolRepository toolRepository;
  @Autowired
  private RentalRepository rentalRepository;
  @Autowired
  private ToolReservationRepository reservationRepository;
  @Autowired
  private PaymentRepository paymentRepository;

  private ToolType drill;
  private ToolType saw;
  private Customer customer;

  @BeforeEach
  public void setUp() {
    clearDatabase();
    drill = toolTypeRepository.save(new ToolType("Drill", 24.99, false));
    saw = toolTypeRepository.save(new ToolType("Saw", 15, false));
    customer = customerRepository.save(new Customer());
  }

  @AfterEach
  public void clearDatabase() {
    repository.deleteAll();
    paymentRepository.deleteAll();
    reservationRepository.deleteAll();
    rentalRepository.deleteAll();
    toolRepository.deleteAll();
    toolTypeRepository.deleteAll();
    customerRepository.deleteAll();
  }

  @Test
  public void testCreateAndReadReview() {
    ToolTypeReview saved =
        repository.save(new ToolTypeReview(4, "Works well", Date.valueOf("2026-11-01"), customer, drill));

    ToolTypeReview found = repository.findByToolTypeIdAndAuthorId(drill.getId(), customer.getId());

    assertNotNull(found);
    assertEquals(saved.getId(), found.getId());
    assertEquals(4, found.getRating());
    assertEquals("Works well", found.getComment());
    assertEquals(Date.valueOf("2026-11-01"), found.getDate());
    assertEquals(customer.getId(), found.getAuthor().getId());
    assertEquals(drill.getId(), found.getToolType().getId());
    assertNull(repository.findByToolTypeIdAndAuthorId(saw.getId(), customer.getId()));
  }

  @Test
  public void testReviewsAreListedNewestFirst() {
    Customer other = customerRepository.save(new Customer());
    repository.save(new ToolTypeReview(3, null, Date.valueOf("2026-10-01"), customer, drill));
    repository.save(new ToolTypeReview(5, null, Date.valueOf("2026-11-01"), other, drill));

    List<ToolTypeReview> reviews = repository.findByToolTypeIdOrderByDateDescIdDesc(drill.getId());

    assertEquals(List.of(5, 3), reviews.stream().map(ToolTypeReview::getRating).toList());
  }

  @Test
  public void testOnlyOneReviewPerCustomerAndToolType() {
    repository.save(new ToolTypeReview(3, null, Date.valueOf("2026-10-01"), customer, drill));

    assertThrows(DataIntegrityViolationException.class,
        () -> repository.save(new ToolTypeReview(5, null, Date.valueOf("2026-10-02"), customer, drill)));
  }

  @Test
  public void testDeleteByToolType() {
    repository.save(new ToolTypeReview(3, null, Date.valueOf("2026-10-01"), customer, drill));
    repository.save(new ToolTypeReview(4, null, Date.valueOf("2026-10-01"), customer, saw));

    repository.deleteByToolType(drill);

    assertTrue(repository.findByToolTypeIdOrderByDateDescIdDesc(drill.getId()).isEmpty());
    assertEquals(1, repository.findByToolTypeIdOrderByDateDescIdDesc(saw.getId()).size());
  }

  @Test
  public void testHasRentedAfterPickingUpAPaidRental() {
    Payment payment = rentDrill(Date.valueOf("2026-10-01"));

    assertTrue(reservationRepository.hasCustomerRentedToolType(customer.getId(), drill.getId()));
    assertFalse(reservationRepository.hasCustomerRentedToolType(customer.getId(), saw.getId()));
    assertFalse(reservationRepository.hasCustomerRentedToolType(customerRepository.save(new Customer()).getId(),
        drill.getId()));

    payment.setRefunded(true);
    paymentRepository.save(payment);
    assertFalse(reservationRepository.hasCustomerRentedToolType(customer.getId(), drill.getId()));
  }

  @Test
  public void testHasNotRentedBeforePickup() {
    rentDrill(null);

    assertFalse(reservationRepository.hasCustomerRentedToolType(customer.getId(), drill.getId()));
  }

  private Payment rentDrill(Date pickedUp) {
    Tool tool = toolRepository.save(new Tool("001DRILL", Tool.ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, drill));
    Rental rental = rentalRepository.save(
        new Rental(Date.valueOf("2026-10-01"), Date.valueOf("2026-10-05"), pickedUp, null));
    reservationRepository.save(new ToolReservation(tool, rental));
    return paymentRepository.save(
        new Payment(25, Date.valueOf("2026-09-30"), Time.valueOf("10:00:00"), customer, rental));
  }
}
