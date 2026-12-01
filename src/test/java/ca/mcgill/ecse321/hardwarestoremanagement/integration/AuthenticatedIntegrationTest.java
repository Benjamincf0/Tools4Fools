package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Manager;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EmployeeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ManagerRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
// Uploaded test images go in build/, not the real uploads folder.
@TestPropertySource(properties = "app.uploads.dir=build/test-uploads")
public abstract class AuthenticatedIntegrationTest {

  private static final String USERNAME = "test-employee";
  private static final String PASSWORD = "test-password";
  private static final String NON_EMPLOYEE_USERNAME = "test-non-employee";
  private static final String MANAGER_USERNAME = "test-manager";

  @Autowired
  protected TestRestTemplate client;

  @Autowired
  private AccountRepository accountRepository;
  @Autowired
  private EmployeeRepository employeeRepository;
  @Autowired
  private ManagerRepository managerRepository;
  @Autowired
  private PasswordEncoder passwordEncoder;

  protected Employee employee;
  protected HttpHeaders authHeaders;

  @BeforeEach
  public void logIn() {
    accountRepository.deleteAll();
    employee = employeeRepository.save(new Employee());
    Account account = new Account(USERNAME, passwordEncoder.encode(PASSWORD), "employee@test.com");
    account.addRole(employee);
    accountRepository.save(account);
    authHeaders = new LoginTestDriver(client).login(USERNAME, PASSWORD).headers();
  }

  @AfterEach
  public void removeTestAccount() {
    accountRepository.deleteAll();
    employeeRepository.delete(employee);
    managerRepository.deleteAll();
  }

  protected HttpHeaders logInWithoutEmployeeRole() {
    accountRepository.save(new Account(NON_EMPLOYEE_USERNAME, passwordEncoder.encode(PASSWORD), "other@test.com"));
    return new LoginTestDriver(client).login(NON_EMPLOYEE_USERNAME, PASSWORD).headers();
  }

  protected HttpHeaders logInAsManager() {
    Manager manager = managerRepository.save(new Manager());
    Account account = new Account(MANAGER_USERNAME, passwordEncoder.encode(PASSWORD), "manager@test.com");
    account.addRole(manager);
    accountRepository.save(account);
    return new LoginTestDriver(client).login(MANAGER_USERNAME, PASSWORD).headers();
  }
}
