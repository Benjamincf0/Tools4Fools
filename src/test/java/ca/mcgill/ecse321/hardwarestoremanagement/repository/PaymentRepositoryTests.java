package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.sql.Date;
import java.sql.Time;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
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
public class PaymentRepositoryTests {

  @Autowired
  private PaymentRepository repository;

  @Autowired
  private CustomerRepository customerRepository;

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
    customerRepository.deleteAll();
    employeeRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  @Test
  public void testCreateAndReadPayment() {
    // Arrange
    Customer customer = customerRepository.save(new Customer());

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

    Payment payment = new Payment(
      49.99,
      Date.valueOf("2026-10-01"),
      Time.valueOf("10:30:00"),
      customer,
      rental
    );

    // Act
    payment = repository.save(payment);

    Payment paymentFromDB = repository.findPaymentById(payment.getId());

    // Assert
    assertNotNull(payment);
    assertNotNull(paymentFromDB);
    assertNotNull(paymentFromDB.getCustomer());
    assertNotNull(paymentFromDB.getService());

    assertEquals(payment.getId(), paymentFromDB.getId());
    assertEquals(49.99, paymentFromDB.getAmount());
    assertEquals(Date.valueOf("2026-10-01"), paymentFromDB.getDate());
    assertEquals(Time.valueOf("10:30:00"), paymentFromDB.getTime());

    assertEquals(customer.getId(), paymentFromDB.getCustomer().getId());
    assertEquals(rental.getId(), paymentFromDB.getService().getId());
  }
}
