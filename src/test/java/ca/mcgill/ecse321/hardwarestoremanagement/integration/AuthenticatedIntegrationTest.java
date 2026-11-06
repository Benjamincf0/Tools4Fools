package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EmployeeRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public abstract class AuthenticatedIntegrationTest {

  private static final String USERNAME = "test-employee";
  private static final String PASSWORD = "test-password";
  private static final String NON_EMPLOYEE_USERNAME = "test-non-employee";

  @Autowired
  protected TestRestTemplate client;

  @Autowired
  private AccountRepository accountRepository;
  @Autowired
  private EmployeeRepository employeeRepository;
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
  }

  protected HttpHeaders logInWithoutEmployeeRole() {
    accountRepository.save(new Account(NON_EMPLOYEE_USERNAME, passwordEncoder.encode(PASSWORD), "other@test.com"));
    return new LoginTestDriver(client).login(NON_EMPLOYEE_USERNAME, PASSWORD).headers();
  }
}
