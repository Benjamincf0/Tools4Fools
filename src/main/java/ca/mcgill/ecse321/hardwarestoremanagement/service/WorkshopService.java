package ca.mcgill.ecse321.hardwarestoremanagement.service;

import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Employee;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Workshop;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CertificateRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.EmployeeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.PaymentRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRegistrationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.WorkshopRepository;

@Service
public class WorkshopService {
    @Autowired
    private WorkshopRepository workshopRepo;
    @Autowired
    private WorkshopRegistrationRepository registrationRepo;
    @Autowired
    private EmployeeRepository employeeRepo;
    @Autowired
    private PaymentRepository paymentRepo;
    @Autowired
    private CertificateRepository certificateRepo;
    @Autowired
    private ToolReservationRepository toolReservationRepo;
    @Autowired
    private ToolTypeService toolTypeService;
    @Autowired
    private ManagerService managerService;
    @Autowired
    private WorkshopPaymentGateway paymentGateway;

    private void validateWorkshop(WorkshopRequestDto req) {
        if (req.startDate() == null || req.endDate() == null || req.startTime() == null || req.endTime() == null)
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "A workshop must have a start and end date and time.");
        if (req.startDate().isBefore(LocalDate.now()))
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "A workshop cannot start in the past.");
        if (req.endDate().isBefore(req.startDate()))
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "The end date cannot be before the start date.");
        if (!req.endTime().isAfter(req.startTime()))
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "The end time must be after the start time.");
        if (req.capacity() <= 0)
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Capacity must be positive.");
        if (req.price() < 0)
            throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Price cannot be negative.");
    }

    private Employee getInstructor(int id) {
        Employee e = employeeRepo.findEmployeeById(id);
        if (e == null)
            throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Instructor not found.");
        return e;
    }

    /** Throws 409 if the instructor teaches another workshop on an overlapping day and time. */
    private void checkInstructorAvailable(Employee instructor, WorkshopRequestDto req, int workshopId) {
        for (Workshop w : workshopRepo.findByTeacher(instructor)) {
            boolean daysOverlap = !req.startDate().isAfter(w.getEndDate().toLocalDate())
                    && !w.getStartDate().toLocalDate().isAfter(req.endDate());
            boolean timesOverlap = req.startTime().isBefore(w.getEndTime().toLocalTime())
                    && w.getStartTime().toLocalTime().isBefore(req.endTime());
            if (w.getId() != workshopId && !w.getCancelled() && daysOverlap && timesOverlap)
                throw new HardwareStoreException(HttpStatus.CONFLICT,
                        "The instructor already teaches a workshop at that time.");
        }
    }

    /**
     * Schedules a workshop. It runs from startTime to endTime on each day from startDate to endDate. Only
     * managers can do this.
     *
     * @throws HardwareStoreException 403 if the user is not a manager, 400 if the data is invalid, 404 if the
     *                                instructor or tool type does not exist, 409 if the instructor is busy
     */
    @Transactional
    public Workshop createWorkshop(WorkshopRequestDto req, String username) {
        managerService.findManager(username);
        validateWorkshop(req);
        Employee instructor = getInstructor(req.teacherId());
        ToolType toolType = toolTypeService.getToolType(req.toolTypeId());
        checkInstructorAvailable(instructor, req, 0);
        Workshop w = new Workshop(Date.valueOf(req.startDate()), Date.valueOf(req.endDate()),
                Time.valueOf(req.startTime()), Time.valueOf(req.endTime()), req.capacity(), req.price(), instructor);
        w.setTeaches(toolType);
        return workshopRepo.save(w);
    }

    /**
     * Updates a workshop's dates, times, capacity, price, instructor and tool type. Only managers can do this.
     *
     * @throws HardwareStoreException 403 if the user is not a manager, 400 if the data is invalid, 404 if the
     *                                workshop, instructor or tool type does not exist, 409 if the instructor is
     *                                busy
     */
    @Transactional
    public Workshop updateWorkshop(int id, WorkshopRequestDto req, String username) {
        managerService.findManager(username);
        validateWorkshop(req);
        Workshop w = getWorkshop(id);
        Employee instructor = getInstructor(req.teacherId());
        ToolType toolType = toolTypeService.getToolType(req.toolTypeId());
        checkInstructorAvailable(instructor, req, id);
        w.setStartDate(Date.valueOf(req.startDate()));
        w.setEndDate(Date.valueOf(req.endDate()));
        w.setStartTime(Time.valueOf(req.startTime()));
        w.setEndTime(Time.valueOf(req.endTime()));
        w.setCapacity(req.capacity());
        w.setPrice(req.price());
        w.setTeacher(instructor);
        w.setTeaches(toolType);
        return workshopRepo.save(w);
    }

    /**
     * Returns the workshop with the given ID.
     *
     * @throws HardwareStoreException 404 if it does not exist
     */
    public Workshop getWorkshop(int id) {
        Workshop w = workshopRepo.findWorkshopById(id);
        if (w == null)
            throw new HardwareStoreException(HttpStatus.NOT_FOUND, "Workshop not found.");
        return w;
    }

    /** Returns how many customers are registered for the workshop. */
    public long countRegistrations(int workshopId) {
        return registrationRepo.countByWorkshopId(workshopId);
    }

    /**
     * Cancels a workshop: refunds every customer who paid for it and marks it as cancelled, so it can no longer
     * be registered for. Only managers can do this.
     *
     * @throws HardwareStoreException 403 if the user is not a manager, 404 if the workshop does not exist,
     *                                409 if it is already cancelled or has already started
     */
    @Transactional
    public Workshop cancelWorkshop(int id, String username) {
        managerService.findManager(username);
        Workshop w = getWorkshop(id);
        if (w.getCancelled())
            throw new HardwareStoreException(HttpStatus.CONFLICT, "The workshop is already cancelled.");
        LocalDateTime start = LocalDateTime.of(w.getStartDate().toLocalDate(), w.getStartTime().toLocalTime());
        if (!LocalDateTime.now().isBefore(start))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "A workshop that has started cannot be cancelled.");
        for (Payment p : paymentRepo.findByService(w)) {
            if (!p.getRefunded()) {
                paymentGateway.refund(p.getAmount());
                p.setRefunded(true);
                paymentRepo.save(p);
            }
        }
        w.setCancelled(true);
        return workshopRepo.save(w);
    }

    /**
     * Deletes a workshop that nobody has paid for, e.g. one scheduled by mistake. Only managers can do this.
     *
     * @throws HardwareStoreException 403 if the user is not a manager, 404 if the workshop does not exist,
     *                                409 if it has payments, certificates or tool reservations
     */
    @Transactional
    public void deleteWorkshop(int id, String username) {
        managerService.findManager(username);
        Workshop w = getWorkshop(id);
        if (paymentRepo.existsByService(w))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Customers have already paid for this workshop.");
        if (certificateRepo.existsByEarnedFrom(w))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Certificates have been issued for this workshop.");
        if (toolReservationRepo.existsByKey_Reserves(w))
            throw new HardwareStoreException(HttpStatus.CONFLICT, "Tools are reserved for this workshop.");
        workshopRepo.delete(w);
    }
}
