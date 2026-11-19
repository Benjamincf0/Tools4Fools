package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.WorkshopDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.service.WorkshopRegistrationService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.security.Principal;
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
      HttpSession session,
      @PathVariable int id,
      @Valid @RequestBody WorkshopDtos.Register request) {
    Object accountId = session.getAttribute("accountId");
    if (!(accountId instanceof Integer actorId))
      throw new HardwareStoreException(HttpStatus.UNAUTHORIZED, "Please log in again");
    return workshops.register(actorId, id, request.paymentToken());
  }

  @PostMapping("/{id}/registrations/{registrationId}/completion")
  public WorkshopDtos.Completion complete(
      Principal principal,
      @PathVariable int id,
      @PathVariable int registrationId) {
    return workshops.complete(id, registrationId, principal.getName());
  }
}
