package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.DiscountRequestDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.DiscountResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.IncentiveProgressDto;
import ca.mcgill.ecse321.hardwarestoremanagement.service.DiscountService;

@RestController
@RequestMapping("/discounts")
public class DiscountController {

  private final DiscountService discountService;

  public DiscountController(DiscountService discountService) {
    this.discountService = discountService;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public DiscountResponseDto create(@RequestBody DiscountRequestDto request, Principal principal) {
    return discountService.createDiscount(request, principal.getName());
  }

  @GetMapping
  public List<DiscountResponseDto> getAll(Principal principal) {
    return discountService.getDiscounts(principal.getName());
  }

  @GetMapping("/my-incentives")
  public List<IncentiveProgressDto> myIncentives(Principal principal) {
    return discountService.getProgress(principal.getName());
  }

  @GetMapping("/{id}")
  public DiscountResponseDto get(@PathVariable("id") int id, Principal principal) {
    return discountService.getDiscount(id, principal.getName());
  }

  @PutMapping("/{id}")
  public DiscountResponseDto update(@PathVariable("id") int id, @RequestBody DiscountRequestDto request,
      Principal principal) {
    return discountService.updateDiscount(id, request, principal.getName());
  }

  /** 204 when the incentive is deleted; 200 with the ended incentive when it had already been used. */
  @DeleteMapping("/{id}")
  public ResponseEntity<DiscountResponseDto> delete(@PathVariable("id") int id, Principal principal) {
    return discountService.deleteDiscount(id, principal.getName())
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.noContent().build());
  }
}
