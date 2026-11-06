package ca.mcgill.ecse321.hardwarestoremanagement.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;

@Service // This class contains the login business logic.
public class LoginService {
  @Autowired
  private AccountRepository accountRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Transactional(readOnly = true) // looks up an account, does not save one
  public Account authenticate(String username, String password) {
    if (username == null || username.isBlank() || password == null || password.isBlank()) {
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Username and password are required.");
    }

    Account account = accountRepository.findAccountByUsername(username);
    if (account == null || account.getPasswordHash() == null || !passwordEncoder.matches(password, account.getPasswordHash())) {
      throw new HardwareStoreException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
    }

    return account;
  }
}
