package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;

public interface EmployeeRepository extends CrudRepository<Employee, Integer> {

    /** Finds the employee by ID, or returns null if not found. */
    Employee findEmployeeById(int id);

}
