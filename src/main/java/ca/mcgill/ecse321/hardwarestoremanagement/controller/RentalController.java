package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolCheckoutRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolReturnRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.service.RentalService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/rentals")
public class RentalController {

  private final RentalService rentalService;

  public RentalController(RentalService rentalService) {
    this.rentalService = rentalService;
  }

  @PostMapping("/quote")
  public RentalDtos.QuoteResponse quote(HttpSession session, @Valid @RequestBody RentalDtos.QuoteRequest request) {
    return rentalService.quote(actorId(session), request);
  }

  /** Whether the logged-in customer or employee has the certificate this tool type needs, if it needs one. */
  @GetMapping("/certification")
  public boolean hasRequiredCertificate(HttpSession session, @RequestParam("toolTypeId") int toolTypeId) {
    return rentalService.hasRequiredCertificate(actorId(session), toolTypeId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public RentalDtos.Created create(HttpSession session, @Valid @RequestBody RentalDtos.CreateRequest request) {
    return rentalService.createRental(actorId(session), request);
  }

  /** Employees only. Without a status, returns the active rentals: awaiting pickup, then checked out. */
  @GetMapping
  public List<RentalResponseDto> listRentals(
      @RequestParam(name = "status", required = false) RentalResponseDto.Status status, Principal principal) {
    return rentalService.listRentals(status, principal.getName());
  }

  @GetMapping("/{rentalId}")
  public RentalResponseDto getRental(@PathVariable("rentalId") int rentalId, Principal principal) {
    return rentalService.describeRental(rentalId, principal.getName());
  }

  @PostMapping("/{rentalId}/checkout")
  public RentalResponseDto recordCheckout(@PathVariable("rentalId") int rentalId,
      @RequestBody ToolCheckoutRequestDto request, Principal principal) {
    rentalService.recordCheckout(rentalId, request, principal.getName());
    return rentalService.describeRental(rentalId, principal.getName());
  }

  @PostMapping("/{rentalId}/return")
  public RentalResponseDto processReturn(@PathVariable("rentalId") int rentalId,
      @RequestBody ToolReturnRequestDto request, Principal principal) {
    rentalService.processReturn(rentalId, request, principal.getName());
    return rentalService.describeRental(rentalId, principal.getName());
  }

  private static int actorId(HttpSession session) {
    Object accountId = session.getAttribute("accountId");
    if (!(accountId instanceof Integer actorId)) {
      throw new HardwareStoreException(HttpStatus.UNAUTHORIZED, "Please log in again");
    }
    return actorId;
  }
}
