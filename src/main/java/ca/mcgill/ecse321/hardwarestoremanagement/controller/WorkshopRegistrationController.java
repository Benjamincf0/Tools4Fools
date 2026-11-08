package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.security.Principal;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.service.WorkshopRegistrationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/workshops")
public class WorkshopRegistrationController {
  private final WorkshopRegistrationService workshops;

  public WorkshopRegistrationController(WorkshopRegistrationService workshops) {
    this.workshops = workshops;
  }

  @GetMapping
  public List<WorkshopDtos.Response> browse() {
    return workshops.browse();
  }

  @GetMapping("/{id}")
  public WorkshopDtos.Response details(@PathVariable int id) {
    return workshops.details(id);
  }

  @PostMapping("/{id}/registrations")
  @ResponseStatus(HttpStatus.CREATED)
  public WorkshopDtos.Registration register(
      Principal principal,
      @PathVariable int id,
      @Valid @RequestBody WorkshopDtos.Register request) {
    return workshops.register(
        principal.getName(), id, request.paymentToken());
  }
}
