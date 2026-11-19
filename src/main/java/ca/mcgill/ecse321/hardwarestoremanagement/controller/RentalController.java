package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolCheckoutRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolReturnRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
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

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public RentalDtos.Created create(HttpSession session, @Valid @RequestBody RentalDtos.CreateRequest request) {
    return rentalService.createRental(actorId(session), request);
  }

  @GetMapping("/{rentalId}")
  public RentalResponseDto getRental(@PathVariable("rentalId") int rentalId, Principal principal) {
    Rental rental = rentalService.getRental(rentalId, principal.getName());
    return new RentalResponseDto(rental, rentalService.getReservedTools(rentalId, principal.getName()));
  }

  @PostMapping("/{rentalId}/checkout")
  public RentalResponseDto recordCheckout(@PathVariable("rentalId") int rentalId,
      @RequestBody ToolCheckoutRequestDto request, Principal principal) {
    Rental rental = rentalService.recordCheckout(rentalId, request, principal.getName());
    return new RentalResponseDto(rental, rentalService.getReservedTools(rentalId, principal.getName()));
  }

  @PostMapping("/{rentalId}/return")
  public RentalResponseDto processReturn(@PathVariable("rentalId") int rentalId,
      @RequestBody ToolReturnRequestDto request, Principal principal) {
    Rental rental = rentalService.processReturn(rentalId, request, principal.getName());
    return new RentalResponseDto(rental, rentalService.getReservedTools(rentalId, principal.getName()));
  }

  private static int actorId(HttpSession session) {
    Object accountId = session.getAttribute("accountId");
    if (!(accountId instanceof Integer actorId)) {
      throw new HardwareStoreException(HttpStatus.UNAUTHORIZED, "Please log in again");
    }
    return actorId;
  }
}
