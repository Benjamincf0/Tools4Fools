package ca.mcgill.ecse321.hardwarestoremanagement.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCategory;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CertificateRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EligibleToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeReviewRepository;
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
    @Autowired
    private ToolTypeReviewRepository reviewRepo;
    @Autowired
    private ManagerService managerService;
    @Autowired
    private ImageStorageService imageStorageService;

    public static final int MAX_DESCRIPTION_LENGTH = 2000;

    private void validateToolType(String name, double dailyRate, String description) {
        if (name == null || name.isEmpty())
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Name is required.");
        if (dailyRate <= 0)
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Daily rate must be positive.");
        if (description != null && description.length() > MAX_DESCRIPTION_LENGTH)
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST,
                "Description must be " + MAX_DESCRIPTION_LENGTH + " characters or fewer.");
    }

    /** Stores a blank description as null, so there is only one way to have no description. */
    private static String blankToNull(String description) {
        return description == null || description.isBlank() ? null : description;
    }

    /**
     * Creates a tool type. Only managers can do this. A null category means {@link ToolCategory#OTHER}, and a
     * null or blank description means none. Newlines in the description are kept.
     *
     * @throws HardwareStoreException 403 if the user is not a manager, 400 if the name is empty, the daily rate
     *                                is not positive or the description is too long, 409 if a tool type with
     *                                this name already exists
     */
    @Transactional
    public ToolType createToolType(
            String name, double dailyRate, boolean requiresCert, ToolCategory category, String description,
            String username) {
        managerService.findManager(username);
        validateToolType(name, dailyRate, description);
        if (toolTypeRepo.existsByName(name))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type already exists.");
        ToolCategory chosen = category == null ? ToolCategory.OTHER : category;
        return toolTypeRepo.save(
            new ToolType(name, null, dailyRate, requiresCert, chosen, blankToNull(description)));
    }

    /**
     * Updates the name, daily rate, certification requirement, category and description of a tool type. Only
     * managers can do this. A null category or description leaves the current one unchanged, and a blank
     * description removes it.
     *
     * @throws HardwareStoreException 403 if the user is not a manager, 400 if the data is invalid, 404 if the
     *                                tool type does not exist, 409 if another tool type already has this name
     */
    @Transactional
    public ToolType updateToolType(
            int id, String name, double dailyRate, boolean requiresCert, ToolCategory category, String description,
            String username) {
        managerService.findManager(username);
        validateToolType(name, dailyRate, description);
        ToolType updatedToolType = getToolType(id);
        if (!updatedToolType.getName().equals(name) && toolTypeRepo.existsByName(name))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type already exists.");
        updatedToolType.setName(name);
        updatedToolType.setDailyRate(dailyRate);
        updatedToolType.setRequiresCertification(requiresCert);
        if (category != null)
            updatedToolType.setCategory(category);
        if (description != null)
            updatedToolType.setDescription(blankToNull(description));
        return toolTypeRepo.save(updatedToolType);
    }

    /**
     * Sets the image of a tool type, replacing any earlier one. Only managers can do this.
     *
     * @throws HardwareStoreException 403 if the user is not a manager, 404 if the tool type does not exist,
     *                                400 if the file is empty, too large, or not a PNG image
     */
    @Transactional
    public ToolType uploadImage(int id, String originalName, byte[] bytes, String username) {
        managerService.findManager(username);
        ToolType t = getToolType(id);
        String oldLocation = t.getImageLocation();
        String newLocation = imageStorageService.save("tool-types/" + id, originalName, bytes);
        t.setImageLocation(newLocation);
        ToolType saved = toolTypeRepo.save(t);
        // Uploading a file with the same name overwrites it, so only a different old file is removed.
        if (oldLocation != null && !oldLocation.equals(newLocation))
            imageStorageService.delete(oldLocation);
        return saved;
    }

    /**
     * Returns the uploaded PNG image of a tool type.
     *
     * @throws HardwareStoreException 404 if the tool type does not exist or has no uploaded image
     */
    public byte[] getImage(int id) {
        ToolType t = getToolType(id);
        if (t.getImageLocation() == null)
            throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Tool type " + id + " has no image.");
        return imageStorageService.load(t.getImageLocation());
    }

    /** Returns all tool types. */
    public List<ToolType> getAllToolTypes() {
        List<ToolType> list = new ArrayList<>();
        toolTypeRepo.findAll().forEach(list::add);
        return list;
    }

    /**
     * Returns the tool type with the given ID.
     *
     * @throws HardwareStoreException 404 if it does not exist
     */
    public ToolType getToolType(int id) {
        ToolType t = toolTypeRepo.findToolTypeById(id);
        if (t == null)
            throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Tool type " + id + " not found.");
        return t;
    }

    /**
     * Deletes a tool type. Only managers can do this.
     *
     * @throws HardwareStoreException 403 if the user is not a manager, 404 if the tool type does not exist,
     *                                409 if it is still used by a tool, workshop, certificate or discount
     */
    @Transactional
    public void deleteToolType(int id, String username) {
        managerService.findManager(username);
        ToolType t = getToolType(id);
        if (toolRepo.existsByType(t))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type still has tools.");
        if (workshopRepo.existsByTeaches(t))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type is used by a workshop.");
        if (certificateRepo.existsByCertifiedFor(t))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type has certificates issued for it.");
        if (eligibleToolTypeRepo.existsByKey_ToolType(t))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tool type is used by a discount.");
        // Reviews belong to the tool type, so they never stop it from being deleted.
        reviewRepo.deleteByToolType(t);
        toolTypeRepo.delete(t);
        if (t.getImageLocation() != null)
            imageStorageService.delete(t.getImageLocation());
    }
}
