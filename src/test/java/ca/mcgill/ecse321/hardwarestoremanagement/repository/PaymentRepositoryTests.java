package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import java.sql.Date;
import java.sql.Time;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class PaymentRepositoryTests {

  @Autowired
  private PaymentRepository repository;

  @Autowired
  private CustomerRepository customerRepository;

  @Autowired
  private RentalRepository rentalRepository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    repository.deleteAll();
    rentalRepository.deleteAll();
    customerRepository.deleteAll();
  }

  @Test
  public void testCreateAndReadPayment() {
    // Arrange
    Customer customer = customerRepository.save(new Customer());

    Rental rental = rentalRepository.save(
      new Rental(
        Date.valueOf("2026-10-01"),
        Date.valueOf("2026-10-05"),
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