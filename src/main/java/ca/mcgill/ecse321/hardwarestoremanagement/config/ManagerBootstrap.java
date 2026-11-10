package ca.mcgill.ecse321.hardwarestoremanagement.config;

import ca.mcgill.ecse321.hardwarestoremanagement.model.*;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.*;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Optional deployment-time provisioning; manager creation is never exposed as public signup. */
@Component
@ConditionalOnProperty(name = "hardwarestore.bootstrap.manager-username")
public class ManagerBootstrap implements ApplicationRunner {
  private final AccountRepository accounts;
  private final ManagerRepository managers;
  private final PasswordEncoder encoder;
  private final String username, password, email;

  public ManagerBootstrap(
      AccountRepository accounts,
      ManagerRepository managers,
      PasswordEncoder encoder,
      @Value("${hardwarestore.bootstrap.manager-username}") String username,
      @Value("${hardwarestore.bootstrap.manager-password:}") String password,
      @Value("${hardwarestore.bootstrap.manager-email:}") String email) {
    this.accounts = accounts;
    this.managers = managers;
    this.encoder = encoder;
    this.username = username;
    this.password = password;
    this.email = email;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (managers.count() > 0) return;
    if (username.isBlank()
        || !username.equals(username.trim())
        || username.length() > 100
        || password.isBlank()
        || password.length() < 8
        || password.getBytes(StandardCharsets.UTF_8).length > 72
        || email.length() > 255
        || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
      throw new IllegalStateException(
          "Valid manager bootstrap username, password and email are required");
    if (accounts.findAccountByUsername(username) != null)
      throw new IllegalStateException("Manager bootstrap username is already in use");
    Account account = new Account(username, encoder.encode(password), email);
    account.addRole(managers.save(new Manager()));
    accounts.save(account);
  }
}
