package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.RentalResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolCheckoutRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolNoteResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolReturnRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ToolVerificationRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.service.ToolCirculationService;

@RestController
public class ToolCirculationController {

  private final ToolCirculationService toolCirculationService;

  public ToolCirculationController(ToolCirculationService toolCirculationService) {
    this.toolCirculationService = toolCirculationService;
  }

  @GetMapping("/rentals/{rentalId}")
  public RentalResponseDto getRental(@PathVariable("rentalId") int rentalId) {
    Rental rental = toolCirculationService.getRental(rentalId);
    return new RentalResponseDto(rental, toolCirculationService.getReservedTools(rentalId));
  }

  @PostMapping("/rentals/{rentalId}/checkout")
  public RentalResponseDto recordCheckout(@PathVariable("rentalId") int rentalId,
      @RequestBody ToolCheckoutRequestDto request) {
    Rental rental = toolCirculationService.recordCheckout(rentalId, request);
    return new RentalResponseDto(rental, toolCirculationService.getReservedTools(rentalId));
  }

  @PostMapping("/rentals/{rentalId}/return")
  public RentalResponseDto processReturn(@PathVariable("rentalId") int rentalId,
      @RequestBody ToolReturnRequestDto request) {
    Rental rental = toolCirculationService.processReturn(rentalId, request);
    return new RentalResponseDto(rental, toolCirculationService.getReservedTools(rentalId));
  }

  @PostMapping("/tools/{toolId}/verification")
  public ToolResponseDto verifyToolReady(@PathVariable("toolId") int toolId,
      @RequestBody ToolVerificationRequestDto request) {
    return new ToolResponseDto(toolCirculationService.verifyToolReady(toolId, request));
  }

  @GetMapping("/tools/{toolId}/notes")
  public List<ToolNoteResponseDto> getToolNotes(@PathVariable("toolId") int toolId) {
    return toolCirculationService.getToolNotes(toolId).stream().map(ToolNoteResponseDto::new).toList();
  }
}
