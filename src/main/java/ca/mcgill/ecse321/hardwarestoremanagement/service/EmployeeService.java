package ca.mcgill.ecse321.hardwarestoremanagement.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.UserRole;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;

@Service
public class EmployeeService {

  private final AccountRepository accountRepository;

  public EmployeeService(AccountRepository accountRepository) {
    this.accountRepository = accountRepository;
  }

  @Transactional(readOnly = true)
  public Employee findEmployee(String username) {
    Account account = accountRepository.findAccountByUsername(username);
    if (account != null) {
      for (UserRole role : account.getRole()) {
        if (role instanceof Employee employee) {
          return employee;
        }
      }
    }
    throw new HardwareStoreException(HttpStatus.FORBIDDEN, "Only employees can perform this action");
  }
}
