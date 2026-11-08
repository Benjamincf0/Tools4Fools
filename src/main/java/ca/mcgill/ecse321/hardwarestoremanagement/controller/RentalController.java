package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.security.Principal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolCheckoutRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolReturnRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.service.RentalService;

@RestController
@RequestMapping("/rentals")
public class RentalController {

  private final RentalService rentalService;

  public RentalController(RentalService rentalService) {
    this.rentalService = rentalService;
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
}
