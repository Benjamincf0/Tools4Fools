package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class CustomerRepositoryTests {

  @Autowired
  private CustomerRepository customerRepository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    customerRepository.deleteAll();
  }

  @Test
  public void testCreateCustomer() {
    // Arrange
    Customer customer = new Customer();
    customer = customerRepository.save(customer);

    // Read from database
    Customer customerFromDB = customerRepository.findCustomerById(customer.getId());

    // Assertions
    assertNotNull(customerFromDB);

    // Id is auto-generated and PK, so it doesn't make sense to test changing it
    // Association to Customer is tested in PaymentRepositoryTests.java
  }
}