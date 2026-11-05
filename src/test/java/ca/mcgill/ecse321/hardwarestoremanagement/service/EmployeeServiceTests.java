package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EmployeeRepository;

@ExtendWith(MockitoExtension.class)
public class EmployeeServiceTests {

  @Mock
  private EmployeeRepository employeeRepository;

  @InjectMocks
  private EmployeeService service;

  @Test
  public void testFindEmployee() {
    Employee employee = new Employee();
    when(employeeRepository.findEmployeeById(7)).thenReturn(employee);

    assertSame(employee, service.findEmployee(7));
  }

  @Test
  public void testFindEmployeeNotFound() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.findEmployee(7));

    assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    assertEquals(List.of("Employee 7 not found"), e.getErrors());
  }

  @Test
  public void testFindEmployeeMissingId() {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, () -> service.findEmployee(null));

    assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    assertEquals(List.of("Employee ID is required"), e.getErrors());
    verify(employeeRepository, never()).findEmployeeById(anyInt());
  }
}
