package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;

public interface AccountRepository extends CrudRepository<Account, Integer> {

    /** Finds the account by ID, or returns null if not found. */
    Account findAccountById(int id);

    Account findAccountByUsername(String username);

}
