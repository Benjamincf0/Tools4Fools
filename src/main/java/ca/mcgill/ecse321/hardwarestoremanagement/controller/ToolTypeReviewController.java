package ca.mcgill.ecse321.hardwarestoremanagement.controller;

import java.security.Principal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ReviewDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.service.ToolTypeReviewService;

@RestController
@RequestMapping("/tool-types/{toolTypeId}/reviews")
public class ToolTypeReviewController {

  private final ToolTypeReviewService service;

  public ToolTypeReviewController(ToolTypeReviewService service) {
    this.service = service;
  }

  @GetMapping
  public ReviewDtos.Summary getReviews(@PathVariable int toolTypeId) {
    return service.getReviews(toolTypeId);
  }

  @GetMapping("/mine")
  public ReviewDtos.Mine getMyReview(@PathVariable int toolTypeId, Principal principal) {
    return service.getMyReview(toolTypeId, principal.getName());
  }

  /** Returns 201 when the review is created and 200 when an existing one is updated. */
  @PutMapping("/mine")
  public ResponseEntity<ReviewDtos.Response> saveMyReview(
      @PathVariable int toolTypeId, @RequestBody ReviewDtos.Request request, Principal principal) {
    ToolTypeReviewService.Saved saved =
        service.saveMyReview(toolTypeId, principal.getName(), request.rating(), request.comment());
    return ResponseEntity.status(saved.created() ? HttpStatus.CREATED : HttpStatus.OK).body(saved.review());
  }

  @DeleteMapping("/mine")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteMyReview(@PathVariable int toolTypeId, Principal principal) {
    service.deleteMyReview(toolTypeId, principal.getName());
  }
}
