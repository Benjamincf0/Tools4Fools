package ca.mcgill.ecse321.hardwarestoremanagement.service;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolNote;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolNoteRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;

@Service
public class ToolService {
    @Autowired
    private ToolRepository toolRepo;

    @Autowired
    private ToolNoteRepository toolNoteRepo;

    @Autowired
    private ToolReservationRepository toolReservationRepo;

    @Autowired
    private ToolTypeService toolTypeService;

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private ManagerService managerService;

    private void validateTool(String serialNumber, ToolStatus status, ToolCondition condition) {
        if (serialNumber == null || serialNumber.isEmpty() || status == null || condition == null) {
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST,
                    "A tool must have a serial number, status, and condition.");
        }
    }

    public List<Tool> getAllTools() {
        List<Tool> list = new ArrayList<>();
        toolRepo.findAll().forEach(list::add);
        return list;
    }

    public Tool getToolById(int id) {
        Tool t = toolRepo.findToolById(id);
        if (t == null)
            throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Tool not found.");
        return t;
    }

    @Transactional
    public Tool createTool(String serialNumber, ToolStatus status, ToolCondition condition, int typeId,
            String username) {
        managerService.findManager(username);
        ToolType toolType = toolTypeService.getToolType(typeId);
        validateTool(serialNumber, status, condition);
        if (status == ToolStatus.AWAITING_INSPECTION) {
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "A new tool cannot be awaiting inspection.");
        }
        if (toolRepo.existsBySerialNumber(serialNumber)) {
            throw new HardwareStoreException(HttpStatus.CONFLICT, "A tool already exists with the same serial number.");
        }
        Tool t = new Tool(serialNumber, status, condition, toolType);
        toolRepo.save(t);
        return t;
    }

    @Transactional
    public Tool updateTool(int id, String serialNumber, ToolStatus status, ToolCondition condition, int typeId,
            String username) {
        managerService.findManager(username);
        ToolType toolType = toolTypeService.getToolType(typeId);
        validateTool(serialNumber, status, condition);
        Tool t = getToolById(id);
        if (status == ToolStatus.IN_CIRCULATION
                && (t.getStatus() == ToolStatus.AWAITING_INSPECTION || t.getStatus() == ToolStatus.UNDER_REPAIR)) {
            throw new HardwareStoreException(HttpStatus.CONFLICT,
                    "A tool must pass verification before returning to circulation.");
        }
        if (!t.getSerialNumber().equals(serialNumber) && toolRepo.existsBySerialNumber(serialNumber))
            throw new HardwareStoreException(HttpStatus.CONFLICT,
                    "Another tool already exists with the same serial number.");
        t.setSerialNumber(serialNumber);
        t.setStatus(status);
        t.setCondition(condition);
        t.setType(toolType);
        toolRepo.save(t);
        return t;
    }

    @Transactional
    public void removeTool(int id, String username) {
        managerService.findManager(username);
        Tool t = getToolById(id); // 404 if missing
        if (toolNoteRepo.existsByTool(t) || toolReservationRepo.existsByKey_ReservedFor(t)) {
            // The tool has history, so keep it and mark it as removed from circulation
            t.setStatus(ToolStatus.REMOVED);
            toolRepo.save(t);
        } else {
            toolRepo.delete(t);
        }
    }

    @Transactional(readOnly = true)
    public List<ToolNote> getToolNotes(int toolId, String username) {
        employeeService.findEmployee(username);
        getToolById(toolId);
        return toolNoteRepo.findByToolId(toolId);
    }

    @Transactional
    public Tool verifyToolReady(int toolId, ToolVerificationRequestDto request, String username) {
        Employee employee = employeeService.findEmployee(username);
        Tool tool = getToolById(toolId);
        if (tool.getStatus() != ToolStatus.AWAITING_INSPECTION && tool.getStatus() != ToolStatus.UNDER_REPAIR) {
            throw new HardwareStoreException(HttpStatus.CONFLICT,
                    "Tool " + toolId + " is not awaiting inspection or repair (status: " + tool.getStatus() + ")");
        }

        List<String> errors = new ArrayList<>();
        if (request.getCondition() == null) {
            errors.add("Condition is required");
        }
        if (!request.isPassed() && (request.getNotes() == null || request.getNotes().isBlank())) {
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
        String notes = request.getNotes() == null ? "" : request.getNotes().trim();
        toolNoteRepo.save(new ToolNote(Date.valueOf(LocalDate.now()), notes, request.getCondition(), tool, employee));
        return toolRepo.save(tool);
    }
}
