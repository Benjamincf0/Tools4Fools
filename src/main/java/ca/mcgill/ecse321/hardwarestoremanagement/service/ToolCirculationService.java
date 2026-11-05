package ca.mcgill.ecse321.hardwarestoremanagement.service;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolCheckoutRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolConditionEntryDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolReturnRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EmployeeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.RentalRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;

@Service
public class ToolCirculationService {

  private final RentalRepository rentalRepository;
  private final ToolRepository toolRepository;
  private final ToolNoteRepository toolNoteRepository;
  private final ToolReservationRepository toolReservationRepository;
  private final EmployeeRepository employeeRepository;

  public ToolCirculationService(RentalRepository rentalRepository, ToolRepository toolRepository,
      ToolNoteRepository toolNoteRepository, ToolReservationRepository toolReservationRepository,
      EmployeeRepository employeeRepository) {
    this.rentalRepository = rentalRepository;
    this.toolRepository = toolRepository;
    this.toolNoteRepository = toolNoteRepository;
    this.toolReservationRepository = toolReservationRepository;
    this.employeeRepository = employeeRepository;
  }

  @Transactional(readOnly = true)
  public Rental getRental(int rentalId) {
    Rental rental = rentalRepository.findRentalById(rentalId);
    if (rental == null) {
      throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Rental " + rentalId + " not found");
    }
    return rental;
  }

  @Transactional(readOnly = true)
  public List<Tool> getReservedTools(int rentalId) {
    getRental(rentalId);
    return findReservedTools(rentalId);
  }

  @Transactional(readOnly = true)
  public List<ToolNote> getToolNotes(int toolId) {
    findTool(toolId);
    return toolNoteRepository.findByToolId(toolId);
  }

  @Transactional
  public Rental recordCheckout(int rentalId, ToolCheckoutRequestDto request) {
    Rental rental = getRental(rentalId);
    if (rental.getDateReturned() != null) {
      throw new HardwareStoreException(HttpStatus.CONFLICT, "Rental " + rentalId + " has already been returned");
    }
    if (rental.getDatePickedUp() != null) {
      throw new HardwareStoreException(HttpStatus.CONFLICT, "Rental " + rentalId + " has already been picked up");
    }
    Employee employee = findEmployee(request.getEmployeeId());

    Map<Integer, Tool> reservedTools = toolsById(findReservedTools(rentalId));
    List<ToolConditionEntryDto> entries = request.getTools() == null ? List.of() : request.getTools();
    List<String> errors = new ArrayList<>();

    Date datePickedUp = request.getDatePickedUp();
    if (datePickedUp == null) {
      errors.add("Pickup date is required");
    } else if (rental.getStartDate() != null && datePickedUp.before(rental.getStartDate())) {
      errors.add("Pickup date cannot be before the rental start date");
    }
    errors.addAll(validateToolEntries(entries, reservedTools, rentalId));
    if (!errors.isEmpty()) {
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, errors);
    }

    List<String> unavailable = new ArrayList<>();
    for (Tool tool : reservedTools.values()) {
      if (tool.getStatus() != ToolStatus.IN_CIRCULATION) {
        unavailable.add("Tool " + tool.getId() + " is not available for checkout (status: " + tool.getStatus() + ")");
      } else if (toolReservationRepository.isCheckedOutByAnotherRental(tool.getId(), rentalId)) {
        unavailable.add("Tool " + tool.getId() + " is currently checked out with another rental");
      }
    }
    if (!unavailable.isEmpty()) {
      throw new HardwareStoreException(HttpStatus.CONFLICT, unavailable);
    }

    rental.setDatePickedUp(datePickedUp);
    for (ToolConditionEntryDto entry : entries) {
      Tool tool = reservedTools.get(entry.getToolId());
      tool.setCondition(entry.getCondition());
      rental.addToolNote(recordNote(tool, employee, datePickedUp, entry.getNotes(), entry.getCondition()));
      toolRepository.save(tool);
    }
    return rentalRepository.save(rental);
  }

  @Transactional
  public Rental processReturn(int rentalId, ToolReturnRequestDto request) {
    Rental rental = getRental(rentalId);
    if (rental.getDateReturned() != null) {
      throw new HardwareStoreException(HttpStatus.CONFLICT, "Rental " + rentalId + " has already been returned");
    }
    if (rental.getDatePickedUp() == null) {
      throw new HardwareStoreException(HttpStatus.CONFLICT, "Rental " + rentalId + " has not been picked up");
    }
    Employee employee = findEmployee(request.getEmployeeId());

    Map<Integer, Tool> reservedTools = toolsById(findReservedTools(rentalId));
    List<ToolConditionEntryDto> entries = request.getTools() == null ? List.of() : request.getTools();
    List<String> errors = new ArrayList<>();

    Date dateReturned = request.getDateReturned();
    if (dateReturned == null) {
      errors.add("Return date is required");
    } else {
      if (dateReturned.before(rental.getDatePickedUp())) {
        errors.add("Return date cannot be before the pickup date");
      }
      if (dateReturned.toLocalDate().isAfter(LocalDate.now())) {
        errors.add("Return date cannot be in the future");
      }
    }
    errors.addAll(validateToolEntries(entries, reservedTools, rentalId));

    Set<Integer> listedToolIds = new HashSet<>();
    for (ToolConditionEntryDto entry : entries) {
      if (entry == null || entry.getToolId() == null) {
        continue;
      }
      listedToolIds.add(entry.getToolId());
      if (entry.isNeedsRepair() && isBlank(entry.getNotes())) {
        errors.add("A repair reason is required for tool " + entry.getToolId());
      }
    }
    for (int toolId : reservedTools.keySet()) {
      if (!listedToolIds.contains(toolId)) {
        errors.add("Tool " + toolId + " from rental " + rentalId + " is missing from the return");
      }
    }
    if (!errors.isEmpty()) {
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, errors);
    }

    rental.setDateReturned(dateReturned);
    for (ToolConditionEntryDto entry : entries) {
      Tool tool = reservedTools.get(entry.getToolId());
      tool.setCondition(entry.getCondition());
      // A tool removed from inventory while it was out stays removed.
      if (tool.getStatus() != ToolStatus.REMOVED) {
        tool.setStatus(entry.isNeedsRepair() ? ToolStatus.UNDER_REPAIR : ToolStatus.AWAITING_INSPECTION);
      }
      rental.addToolNote(recordNote(tool, employee, dateReturned, entry.getNotes(), entry.getCondition()));
      toolRepository.save(tool);
    }
    return rentalRepository.save(rental);
  }

  @Transactional
  public Tool verifyToolReady(int toolId, ToolVerificationRequestDto request) {
    Tool tool = findTool(toolId);
    Employee employee = findEmployee(request.getEmployeeId());
    if (tool.getStatus() != ToolStatus.AWAITING_INSPECTION && tool.getStatus() != ToolStatus.UNDER_REPAIR) {
      throw new HardwareStoreException(HttpStatus.CONFLICT,
          "Tool " + toolId + " is not awaiting inspection or repair (status: " + tool.getStatus() + ")");
    }

    List<String> errors = new ArrayList<>();
    if (request.getCondition() == null) {
      errors.add("Condition is required");
    }
    if (!request.isPassed() && isBlank(request.getNotes())) {
      errors.add("A reason is required when a tool fails verification");
    }
    if (request.isPassed() && request.getCondition() == ToolCondition.DAMAGED) {
      errors.add("A damaged tool cannot be made available for rental");
    }
    if (!errors.isEmpty()) {
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, errors);
    }

    tool.setCondition(request.getCondition());
    tool.setStatus(request.isPassed() ? ToolStatus.IN_CIRCULATION : ToolStatus.UNDER_REPAIR);
    recordNote(tool, employee, Date.valueOf(LocalDate.now()), request.getNotes(), request.getCondition());
    return toolRepository.save(tool);
  }

  private List<String> validateToolEntries(List<ToolConditionEntryDto> entries, Map<Integer, Tool> reservedTools,
      int rentalId) {
    List<String> errors = new ArrayList<>();
    Set<Integer> seen = new HashSet<>();
    for (ToolConditionEntryDto entry : entries) {
      if (entry == null) {
        errors.add("Tool entries must not be empty");
        continue;
      }
      Integer toolId = entry.getToolId();
      if (toolId == null) {
        errors.add("Tool ID is required for every tool entry");
        continue;
      }
      if (!seen.add(toolId)) {
        errors.add("Tool " + toolId + " is listed more than once");
      } else if (!reservedTools.containsKey(toolId)) {
        errors.add("Tool " + toolId + " is not part of rental " + rentalId);
      }
      if (entry.getCondition() == null) {
        errors.add("Condition is required for tool " + toolId);
      }
    }
    return errors;
  }

  private ToolNote recordNote(Tool tool, Employee author, Date date, String notes, ToolCondition condition) {
    ToolNote note = new ToolNote(date, notes == null ? "" : notes.trim(), condition, tool, author);
    return toolNoteRepository.save(note);
  }

  private List<Tool> findReservedTools(int rentalId) {
    return toolReservationRepository.findByKeyReservesId(rentalId).stream()
        .map(ToolReservation::getReservedFor)
        .toList();
  }

  private Tool findTool(int toolId) {
    Tool tool = toolRepository.findToolById(toolId);
    if (tool == null) {
      throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Tool " + toolId + " not found");
    }
    return tool;
  }

  private Employee findEmployee(Integer employeeId) {
    if (employeeId == null) {
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Employee ID is required");
    }
    Employee employee = employeeRepository.findEmployeeById(employeeId);
    if (employee == null) {
      throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Employee " + employeeId + " not found");
    }
    return employee;
  }

  private static Map<Integer, Tool> toolsById(List<Tool> tools) {
    Map<Integer, Tool> byId = new LinkedHashMap<>();
    for (Tool tool : tools) {
      byId.put(tool.getId(), tool);
    }
    return byId;
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
