package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import org.springframework.data.repository.CrudRepository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;

public interface EmployeeRepository extends CrudRepository<Employee, Integer> {

    Employee findEmployeeById(int id);

}
