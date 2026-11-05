package ca.mcgill.ecse321.hardwarestoremanagement.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EmployeeRepository;

@Service
public class EmployeeService {

  private final EmployeeRepository employeeRepository;

  public EmployeeService(EmployeeRepository employeeRepository) {
    this.employeeRepository = employeeRepository;
  }

  public Employee findEmployee(Integer employeeId) {
    if (employeeId == null) {
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Employee ID is required");
    }
    Employee employee = employeeRepository.findEmployeeById(employeeId);
    if (employee == null) {
      throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Employee " + employeeId + " not found");
    }
    return employee;
  }
}
