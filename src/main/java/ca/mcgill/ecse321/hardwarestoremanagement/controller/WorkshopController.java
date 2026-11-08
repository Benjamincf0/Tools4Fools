package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.service.WorkshopService;

@RestController
@RequestMapping("/workshops")
public class WorkshopController {
    @Autowired
    private WorkshopService service;

    @GetMapping
    public List<WorkshopResponseDto> getAll() {
        return service.getAllWorkshops().stream().map(WorkshopResponseDto::new).toList();
    }

    @GetMapping("/{id}")
    public WorkshopResponseDto get(@PathVariable int id) {
        return new WorkshopResponseDto(service.getWorkshop(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WorkshopResponseDto create(@RequestBody WorkshopRequestDto req, Principal principal) {
        return new WorkshopResponseDto(service.createWorkshop(req, principal.getName()));
    }

    @PutMapping("/{id}")
    public WorkshopResponseDto update(@PathVariable int id, @RequestBody WorkshopRequestDto req, Principal principal) {
        return new WorkshopResponseDto(service.updateWorkshop(id, req, principal.getName()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable int id, Principal principal) {
        service.deleteWorkshop(id, principal.getName());
    }
}
