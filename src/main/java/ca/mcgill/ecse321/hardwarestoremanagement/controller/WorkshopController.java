package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.service.WorkshopService;

/** Manager-only workshop scheduling. Browsing is in WorkshopRegistrationController. */
@RestController
@RequestMapping("/workshops")
public class WorkshopController {
    @Autowired
    private WorkshopService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WorkshopDtos.Response create(@RequestBody WorkshopRequestDto req, Principal principal) {
        // A new workshop has no registrations yet
        return new WorkshopDtos.Response(service.createWorkshop(req, principal.getName()), 0);
    }

    @PutMapping("/{id}")
    public WorkshopDtos.Response update(@PathVariable int id, @RequestBody WorkshopRequestDto req,
            Principal principal) {
        return new WorkshopDtos.Response(service.updateWorkshop(id, req, principal.getName()),
                service.countRegistrations(id));
    }

    @PostMapping("/{id}/cancellation")
    public WorkshopDtos.Response cancel(@PathVariable int id, Principal principal) {
        return new WorkshopDtos.Response(service.cancelWorkshop(id, principal.getName()),
                service.countRegistrations(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable int id, Principal principal) {
        service.deleteWorkshop(id, principal.getName());
    }
}
