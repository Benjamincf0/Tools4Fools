package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.UserRole;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Manager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import jakarta.persistence.EntityManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class AccountRepositoryTests {

  @Autowired
  private AccountRepository accountRepository;

  @Autowired
  private ManagerRepository managerRepository;

  @Autowired
  private EntityManager entityManager;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    accountRepository.deleteAll();
    managerRepository.deleteAll();
  }

  @Test
  @Transactional
  public void testCreateAccount() {
    // Arrange
    String username = "Alice";
    String passwordHash = "sd27s7cx";
    String email = "alice@apple.com";
    Account account = new Account(username, passwordHash, email);

    Manager manager = managerRepository.save(new Manager());

    account.addRole(manager);
    account = accountRepository.save(account);

    // Read from database
    entityManager.flush();
    entityManager.clear();
    Account accountFromDB = accountRepository.findAccountById(account.getId());

    // Assertions
    assertNotNull(accountFromDB);
    assertEquals(username, accountFromDB.getUsername());
    assertEquals(passwordHash, accountFromDB.getPasswordHash());
    assertEquals(email, accountFromDB.getEmail());
    assertEquals(manager.getId(), accountFromDB.getRole(0).getId());
  }
}