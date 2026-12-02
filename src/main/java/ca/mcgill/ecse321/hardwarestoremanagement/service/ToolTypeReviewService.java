package ca.mcgill.ecse321.hardwarestoremanagement.service;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ReviewDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolTypeReview;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeReviewRepository;

@Service
public class ToolTypeReviewService {

  public static final int MAX_COMMENT_LENGTH = 1000;
  public static final String NOT_RENTED = "You can't leave a review without having rented this tool";
  public static final String NOT_CUSTOMER = "Only customers can leave reviews";

  private final ToolTypeReviewRepository reviewRepository;
  private final ToolReservationRepository reservationRepository;
  private final AccountRepository accountRepository;
  private final ToolTypeService toolTypeService;
  private final CustomerService customerService;

  public ToolTypeReviewService(ToolTypeReviewRepository reviewRepository,
      ToolReservationRepository reservationRepository, AccountRepository accountRepository,
      ToolTypeService toolTypeService, CustomerService customerService) {
    this.reviewRepository = reviewRepository;
    this.reservationRepository = reservationRepository;
    this.accountRepository = accountRepository;
    this.toolTypeService = toolTypeService;
    this.customerService = customerService;
  }

  /** Everyone can read a tool type's reviews. @throws HardwareStoreException 404 if the tool type doesn't exist */
  @Transactional(readOnly = true)
  public ReviewDtos.Summary getReviews(int toolTypeId) {
    toolTypeService.getToolType(toolTypeId);
    List<ReviewDtos.Response> reviews = reviewRepository.findByToolTypeIdOrderByDateDescIdDesc(toolTypeId)
        .stream().map(this::describe).toList();
    double average = reviews.stream().mapToInt(ReviewDtos.Response::rating).average().orElse(0);
    return new ReviewDtos.Summary(average, reviews.size(), reviews);
  }

  /** Whether the signed-in account may review the tool type, and its existing review. */
  @Transactional(readOnly = true)
  public ReviewDtos.Mine getMyReview(int toolTypeId, String username) {
    toolTypeService.getToolType(toolTypeId);
    Customer customer;
    try {
      customer = customerService.findCustomer(username);
    } catch (HardwareStoreException e) {
      return new ReviewDtos.Mine(false, NOT_CUSTOMER, null);
    }
    ToolTypeReview review = reviewRepository.findByToolTypeIdAndAuthorId(toolTypeId, customer.getId());
    boolean rented = reservationRepository.hasCustomerRentedToolType(customer.getId(), toolTypeId);
    return new ReviewDtos.Mine(rented, rented ? null : NOT_RENTED, review == null ? null : describe(review));
  }

  /**
   * Creates the customer's review of the tool type, or updates it if they already have one.
   *
   * @return the review and whether it was created
   * @throws HardwareStoreException 404 if the tool type doesn't exist, 403 if the account isn't a customer or
   *                                hasn't rented this tool type, 400 if the rating or comment is invalid
   */
  @Transactional
  public Saved saveMyReview(int toolTypeId, String username, Integer rating, String comment) {
    ToolType toolType = toolTypeService.getToolType(toolTypeId);
    Customer customer = findCustomer(username);
    if (!reservationRepository.hasCustomerRentedToolType(customer.getId(), toolTypeId)) {
      throw new HardwareStoreException(HttpStatus.FORBIDDEN, NOT_RENTED);
    }
    String trimmed = comment == null || comment.isBlank() ? null : comment.trim();
    List<String> errors = new ArrayList<>();
    if (rating == null || rating < 1 || rating > 5) {
      errors.add("Rating must be between 1 and 5");
    }
    if (trimmed != null && trimmed.length() > MAX_COMMENT_LENGTH) {
      errors.add("Comment must be " + MAX_COMMENT_LENGTH + " characters or fewer");
    }
    if (!errors.isEmpty()) {
      throw new HardwareStoreException(HttpStatus.BAD_REQUEST, errors);
    }

    Date today = Date.valueOf(LocalDate.now());
    ToolTypeReview review = reviewRepository.findByToolTypeIdAndAuthorId(toolTypeId, customer.getId());
    boolean created = review == null;
    if (created) {
      review = new ToolTypeReview(rating, trimmed, today, customer, toolType);
    } else {
      review.setRating(rating);
      review.setComment(trimmed);
      review.setDate(today);
    }
    return new Saved(describe(reviewRepository.save(review)), created);
  }

  /** @throws HardwareStoreException 403 if the account isn't a customer, 404 if they have no review here */
  @Transactional
  public void deleteMyReview(int toolTypeId, String username) {
    toolTypeService.getToolType(toolTypeId);
    Customer customer = findCustomer(username);
    ToolTypeReview review = reviewRepository.findByToolTypeIdAndAuthorId(toolTypeId, customer.getId());
    if (review == null) {
      throw new HardwareStoreException(HttpStatus.NOT_FOUND, "You have not reviewed this tool");
    }
    reviewRepository.delete(review);
  }

  public record Saved(ReviewDtos.Response review, boolean created) {}

  private Customer findCustomer(String username) {
    try {
      return customerService.findCustomer(username);
    } catch (HardwareStoreException e) {
      throw new HardwareStoreException(HttpStatus.FORBIDDEN, NOT_CUSTOMER);
    }
  }

  private ReviewDtos.Response describe(ToolTypeReview review) {
    return new ReviewDtos.Response(review.getId(), review.getRating(), review.getComment(), review.getDate(),
        accountRepository.findUsernameByRoleId(review.getAuthor().getId()));
  }
}
