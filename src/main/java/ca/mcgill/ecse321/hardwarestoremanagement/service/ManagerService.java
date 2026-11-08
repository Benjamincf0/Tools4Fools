package ca.mcgill.ecse321.hardwarestoremanagement.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Manager;
import ca.mcgill.ecse321.hardwarestoremanagement.model.UserRole;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;

@Service
public class ManagerService {

  private final AccountRepository accountRepository;

  public ManagerService(AccountRepository accountRepository) {
    this.accountRepository = accountRepository;
  }

  /**
   * Returns the manager role of the given account, or throws 403 if the account
   * is not a manager.
   */
  @Transactional(readOnly = true)
  public Manager findManager(String username) {
    Account account = accountRepository.findAccountByUsername(username);
    if (account != null) {
      for (UserRole role : account.getRole()) {
        if (role instanceof Manager manager) {
          return manager;
        }
      }
    }
    throw new HardwareStoreException(HttpStatus.FORBIDDEN, "Only managers can perform this action");
  }
}
