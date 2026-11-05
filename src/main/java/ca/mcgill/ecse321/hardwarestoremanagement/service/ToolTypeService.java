package ca.mcgill.ecse321.hardwarestoremanagement.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CertificateRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EligibleToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRepository;

@Service
public class ToolTypeService {
    @Autowired
    private ToolTypeRepository toolTypeRepo;
    @Autowired
    private ToolRepository toolRepo;
    @Autowired
    private WorkshopRepository workshopRepo;
    @Autowired
    private CertificateRepository certificateRepo;
    @Autowired
    private EligibleToolTypeRepository eligibleToolTypeRepo;

    private void validateToolType(String name, double dailyRate) {
        if (name == null || name.isBlank())
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Name is required.");
        if (dailyRate <= 0)
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Daily rate must be positive.");
    }

    @Transactional
    public ToolType createToolType(String name, double dailyRate, boolean requiresCert) {
        validateToolType(name, dailyRate);
        name = name.trim();
        if (toolTypeRepo.existsByNameIgnoreCase(name))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type already exists.");
        return toolTypeRepo.save(new ToolType(name, dailyRate, requiresCert));
    }

    @Transactional
    public ToolType updateToolType(int id, String name, double dailyRate, boolean requiresCert) {
        validateToolType(name, dailyRate);
        name = name.trim();
        ToolType updatedToolType = getToolType(id);
        if (!updatedToolType.getName().equalsIgnoreCase(name) && toolTypeRepo.existsByNameIgnoreCase(name))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type already exists.");
        updatedToolType.setName(name);
        updatedToolType.setDailyRate(dailyRate);
        updatedToolType.setRequiresCertification(requiresCert);
        return toolTypeRepo.save(updatedToolType);
    }

    public List<ToolType> getAllToolTypes() {
        List<ToolType> list = new ArrayList<>();
        toolTypeRepo.findAll().forEach(list::add);
        return list;
    }

    public ToolType getToolType(int id) {
        ToolType t = toolTypeRepo.findToolTypeById(id);
        if (t == null)
            throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Tool type " + id + " not found.");
        return t;
    }

    @Transactional
    public void deleteToolType(int id) {
        ToolType t = getToolType(id);
        if (toolRepo.existsByType(t))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type still has tools.");
        if (workshopRepo.existsByTeaches(t))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type is used by a workshop.");
        if (certificateRepo.existsByCertifiedFor(t))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type has certificates issued for it.");
        if (eligibleToolTypeRepo.existsByKey_ToolType(t))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type is used by a discount.");
        toolTypeRepo.delete(t);
    }
}
