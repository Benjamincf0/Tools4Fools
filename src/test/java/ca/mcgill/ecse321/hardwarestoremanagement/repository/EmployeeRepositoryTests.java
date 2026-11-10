package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class EmployeeRepositoryTests {

  @Autowired
  private EmployeeRepository employeeRepository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    employeeRepository.deleteAll();
  }

  @Test
  public void testCreateEmployee() {
    // Arrange
    Employee employee = new Employee();
    employee = employeeRepository.save(employee);

    // Read from database
    Employee employeeFromDB = employeeRepository.findEmployeeById(employee.getId());

    // Assertions
    assertNotNull(employeeFromDB);

    // Id is auto-generated and PK, so it doesn't make sense to test changing it
    // Association to Employee is tested in ToolNoteRepositoryTests.java
  }
}