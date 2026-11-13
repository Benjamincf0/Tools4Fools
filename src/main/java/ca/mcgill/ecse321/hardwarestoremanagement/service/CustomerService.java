package ca.mcgill.ecse321.hardwarestoremanagement.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.UserRole;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;

@Service
public class CustomerService {

  private final AccountRepository accountRepository;

  public CustomerService(AccountRepository accountRepository) {
    this.accountRepository = accountRepository;
  }

  @Transactional(readOnly = true)
  public Customer findCustomer(String username) {
    Account account = accountRepository.findAccountByUsername(username);
    if (account != null) {
      for (UserRole role : account.getRole()) {
        if (role instanceof Customer customer) {
          return customer;
        }
      }
    }
    throw new HardwareStoreException(HttpStatus.FORBIDDEN, "Only customers can perform this action");
  }
}
