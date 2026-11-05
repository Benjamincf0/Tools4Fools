package ca.mcgill.ecse321.hardwarestoremanagement.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool.ToolStatus;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;

@Service
public class ToolService {
    @Autowired
    private ToolRepository toolRepo;

    @Autowired
    private ToolTypeService toolTypeService;

    private void validateTool(String serialNumber, ToolStatus status, ToolCondition condition, ToolType toolType) {
        if (serialNumber == null || serialNumber.isBlank() || status == null || condition == null || toolType == null) {
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST,
                    "A tool must have a serial number, status, condition, and toolType.");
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
    public Tool createTool(String serialNumber, ToolStatus status, ToolCondition condition, int typeId) {
        ToolType toolType = toolTypeService.getToolType(typeId);
        validateTool(serialNumber, status, condition, toolType);
        if (toolRepo.existsBySerialNumber(serialNumber)) {
            throw new HardwareStoreException(HttpStatus.CONFLICT, "A tool already exists with the same serial number.");
        }
        Tool t = new Tool(serialNumber, status, condition, toolType);
        toolRepo.save(t);
        return t;
    }

    @Transactional
    public Tool updateTool(int id, String serialNumber, ToolStatus status, ToolCondition condition, int typeId) {
        ToolType toolType = toolTypeService.getToolType(typeId);
        validateTool(serialNumber, status, condition, toolType);
        Tool t = getToolById(id);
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

    public void removeTool(int id) {
        Tool t = getToolById(id); // 404 if missing
        t.setStatus(ToolStatus.REMOVED);
        toolRepo.save(t);
    }
}
