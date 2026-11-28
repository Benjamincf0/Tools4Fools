package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import org.springframework.data.repository.CrudRepository;

public interface AccountRepository extends CrudRepository<Account, Integer> {

  /** Finds the account by ID, or returns null if not found. */
  Account findAccountById(int id);

  /** Serializes purchase-profile creation for existing employee accounts. */
  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query("select a from Account a where a.id = :id")
  Account findForWorkshopRegistration(
      @org.springframework.data.repository.query.Param("id") int id);

  Account findAccountByUsername(String username);

  /** Finds the username of the account holding the given role, or returns null if none does. */
  @org.springframework.data.jpa.repository.Query(
      "select a.username from Account a join a.role r where r.id = :roleId")
  String findUsernameByRoleId(@org.springframework.data.repository.query.Param("roleId") int roleId);

  /** Finds every account that has an Employee role. */
  @org.springframework.data.jpa.repository.Query(
      "select a from Account a join a.role r where type(r) = Employee")
  java.util.List<Account> findEmployeeAccounts();
}
