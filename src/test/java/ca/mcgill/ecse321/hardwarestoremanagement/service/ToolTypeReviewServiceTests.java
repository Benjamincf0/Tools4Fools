package ca.mcgill.ecse321.hardwarestoremanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ReviewDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolTypeReview;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeReviewRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class ToolTypeReviewServiceTests {

  @Mock
  private ToolTypeReviewRepository reviewRepository;
  @Mock
  private ToolReservationRepository reservationRepository;
  @Mock
  private AccountRepository accountRepository;
  @Mock
  private ToolTypeService toolTypeService;
  @Mock
  private CustomerService customerService;

  @InjectMocks
  private ToolTypeReviewService service;

  private static final int TOOL_TYPE_ID = 7;
  private static final int CUSTOMER_ID = 3;
  private static final String USERNAME = "renter";

  private ToolType toolType;
  private Customer customer;

  @BeforeEach
  public void setUp() {
    toolType = new ToolType("Drill", 24.99, false);
    toolType.setId(TOOL_TYPE_ID);
    customer = new Customer();
    customer.setId(CUSTOMER_ID);
    when(toolTypeService.getToolType(TOOL_TYPE_ID)).thenReturn(toolType);
    when(customerService.findCustomer(USERNAME)).thenReturn(customer);
    when(accountRepository.findUsernameByRoleId(CUSTOMER_ID)).thenReturn(USERNAME);
    when(reviewRepository.save(any(ToolTypeReview.class))).thenAnswer(invocation -> invocation.getArgument(0));
  }

  private void hasRented(boolean rented) {
    when(reservationRepository.hasCustomerRentedToolType(CUSTOMER_ID, TOOL_TYPE_ID)).thenReturn(rented);
  }

  private ToolTypeReview existingReview(int rating) {
    ToolTypeReview review = new ToolTypeReview(rating, "Old", Date.valueOf("2026-10-01"), customer, toolType);
    review.setId(11);
    when(reviewRepository.findByToolTypeIdAndAuthorId(TOOL_TYPE_ID, CUSTOMER_ID)).thenReturn(review);
    return review;
  }

  private static HardwareStoreException assertFails(HttpStatus status, Executable action) {
    HardwareStoreException e = assertThrows(HardwareStoreException.class, action);
    assertEquals(status, e.getStatus());
    return e;
  }

  // getReviews

  @Test
  public void testGetReviewsWithAverage() {
    when(reviewRepository.findByToolTypeIdOrderByDateDescIdDesc(TOOL_TYPE_ID)).thenReturn(List.of(
        new ToolTypeReview(5, "Great", Date.valueOf("2026-11-02"), customer, toolType),
        new ToolTypeReview(2, null, Date.valueOf("2026-11-01"), customer, toolType)));

    ReviewDtos.Summary summary = service.getReviews(TOOL_TYPE_ID);

    assertEquals(3.5, summary.averageRating());
    assertEquals(2, summary.count());
    assertEquals("Great", summary.reviews().get(0).comment());
    assertEquals(USERNAME, summary.reviews().get(0).authorUsername());
  }

  @Test
  public void testGetReviewsWhenThereAreNone() {
    when(reviewRepository.findByToolTypeIdOrderByDateDescIdDesc(TOOL_TYPE_ID)).thenReturn(List.of());

    ReviewDtos.Summary summary = service.getReviews(TOOL_TYPE_ID);

    assertEquals(0, summary.averageRating());
    assertEquals(0, summary.count());
  }

  @Test
  public void testGetReviewsUnknownToolType() {
    when(toolTypeService.getToolType(99))
        .thenThrow(new HardwareStoreException(HttpStatus.NOT_FOUND, "Tool type 99 not found."));

    assertFails(HttpStatus.NOT_FOUND, () -> service.getReviews(99));
  }

  // getMyReview

  @Test
  public void testGetMyReviewAfterRenting() {
    hasRented(true);
    existingReview(4);

    ReviewDtos.Mine mine = service.getMyReview(TOOL_TYPE_ID, USERNAME);

    assertTrue(mine.canReview());
    assertNull(mine.reason());
    assertEquals(4, mine.review().rating());
  }

  @Test
  public void testGetMyReviewWithoutRenting() {
    hasRented(false);

    ReviewDtos.Mine mine = service.getMyReview(TOOL_TYPE_ID, USERNAME);

    assertFalse(mine.canReview());
    assertEquals(ToolTypeReviewService.NOT_RENTED, mine.reason());
    assertNull(mine.review());
  }

  @Test
  public void testGetMyReviewNotACustomer() {
    when(customerService.findCustomer("employee"))
        .thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, "Only customers can perform this action"));

    ReviewDtos.Mine mine = service.getMyReview(TOOL_TYPE_ID, "employee");

    assertFalse(mine.canReview());
    assertEquals(ToolTypeReviewService.NOT_CUSTOMER, mine.reason());
  }

  // saveMyReview

  @Test
  public void testCreateReview() {
    hasRented(true);

    ToolTypeReviewService.Saved saved = service.saveMyReview(TOOL_TYPE_ID, USERNAME, 5, "  Solid drill \n");

    assertTrue(saved.created());
    ArgumentCaptor<ToolTypeReview> captor = ArgumentCaptor.forClass(ToolTypeReview.class);
    verify(reviewRepository).save(captor.capture());
    ToolTypeReview review = captor.getValue();
    assertEquals(5, review.getRating());
    assertEquals("Solid drill", review.getComment());
    assertEquals(Date.valueOf(LocalDate.now()), review.getDate());
    assertSame(customer, review.getAuthor());
    assertSame(toolType, review.getToolType());
    assertEquals(USERNAME, saved.review().authorUsername());
  }

  @Test
  public void testUpdateReview() {
    hasRented(true);
    ToolTypeReview existing = existingReview(2);

    ToolTypeReviewService.Saved saved = service.saveMyReview(TOOL_TYPE_ID, USERNAME, 4, "Better after all");

    assertFalse(saved.created());
    verify(reviewRepository).save(existing);
    assertEquals(4, existing.getRating());
    assertEquals("Better after all", existing.getComment());
    assertEquals(11, saved.review().id());
  }

  @Test
  public void testBlankCommentIsStoredAsNull() {
    hasRented(true);

    ToolTypeReviewService.Saved saved = service.saveMyReview(TOOL_TYPE_ID, USERNAME, 3, "   ");

    assertNull(saved.review().comment());
  }

  @Test
  public void testSaveReviewWithoutRenting() {
    hasRented(false);

    HardwareStoreException e = assertFails(HttpStatus.FORBIDDEN,
        () -> service.saveMyReview(TOOL_TYPE_ID, USERNAME, 5, null));

    assertEquals(ToolTypeReviewService.NOT_RENTED, e.getMessage());
    verify(reviewRepository, never()).save(any());
  }

  @Test
  public void testSaveReviewNotACustomer() {
    when(customerService.findCustomer("employee"))
        .thenThrow(new HardwareStoreException(HttpStatus.FORBIDDEN, "Only customers can perform this action"));

    HardwareStoreException e = assertFails(HttpStatus.FORBIDDEN,
        () -> service.saveMyReview(TOOL_TYPE_ID, "employee", 5, null));

    assertEquals(ToolTypeReviewService.NOT_CUSTOMER, e.getMessage());
  }

  @Test
  public void testSaveReviewInvalidRatingAndComment() {
    hasRented(true);
    String longComment = "a".repeat(ToolTypeReviewService.MAX_COMMENT_LENGTH + 1);

    HardwareStoreException e = assertFails(HttpStatus.BAD_REQUEST,
        () -> service.saveMyReview(TOOL_TYPE_ID, USERNAME, 6, longComment));

    assertEquals(List.of("Rating must be between 1 and 5", "Comment must be 1000 characters or fewer"),
        e.getErrors());
    verify(reviewRepository, never()).save(any());
  }

  @Test
  public void testSaveReviewRatingTooLowOrMissing() {
    hasRented(true);

    assertFails(HttpStatus.BAD_REQUEST, () -> service.saveMyReview(TOOL_TYPE_ID, USERNAME, 0, null));
    assertFails(HttpStatus.BAD_REQUEST, () -> service.saveMyReview(TOOL_TYPE_ID, USERNAME, null, null));
  }

  // deleteMyReview

  @Test
  public void testDeleteMyReview() {
    ToolTypeReview existing = existingReview(3);

    service.deleteMyReview(TOOL_TYPE_ID, USERNAME);

    verify(reviewRepository).delete(existing);
  }

  @Test
  public void testDeleteMyReviewWhenThereIsNone() {
    assertFails(HttpStatus.NOT_FOUND, () -> service.deleteMyReview(TOOL_TYPE_ID, USERNAME));
  }
}
