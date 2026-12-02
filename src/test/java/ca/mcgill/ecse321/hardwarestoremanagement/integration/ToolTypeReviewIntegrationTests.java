package ca.mcgill.ecse321.hardwarestoremanagement.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Date;
import java.sql.Time;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ErrorResponseDto;
import ca.mcgill.ecse321.hardwarestoremanagement.dto.ReviewDtos;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Customer;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Rental;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Tool;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolReservation;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.AccountRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.CustomerRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.PaymentRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.RentalRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolReservationRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeRepository;
import ca.mcgill.ecse321.hardwarestoremanagement.repository.ToolTypeReviewRepository;

public class ToolTypeReviewIntegrationTests extends AuthenticatedIntegrationTest {

  private static final String PASSWORD = "customer-password";

  @Autowired
  private ToolTypeReviewRepository reviewRepository;
  @Autowired
  private ToolTypeRepository toolTypeRepository;
  @Autowired
  private ToolRepository toolRepository;
  @Autowired
  private RentalRepository rentalRepository;
  @Autowired
  private ToolReservationRepository reservationRepository;
  @Autowired
  private PaymentRepository paymentRepository;
  @Autowired
  private CustomerRepository customerRepository;
  @Autowired
  private AccountRepository accountRepository;
  @Autowired
  private PasswordEncoder passwordEncoder;

  private ToolType drill;

  @BeforeEach
  public void setUp() {
    clearDatabase();
    drill = toolTypeRepository.save(new ToolType("Drill", 24.99, false));
  }

  @AfterEach
  public void cleanUp() {
    clearDatabase();
    accountRepository.deleteAll();
    customerRepository.deleteAll();
  }

  private void clearDatabase() {
    reviewRepository.deleteAll();
    paymentRepository.deleteAll();
    reservationRepository.deleteAll();
    rentalRepository.deleteAll();
    toolRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  private Customer createCustomer(String username) {
    Customer customer = customerRepository.save(new Customer());
    Account account = new Account(username, passwordEncoder.encode(PASSWORD), username + "@test.com");
    account.addRole(customer);
    accountRepository.save(account);
    return customer;
  }

  private HttpHeaders logIn(String username) {
    return new LoginTestDriver(client).login(username, PASSWORD).headers();
  }

  private void pickUpDrill(Customer customer) {
    Tool tool = toolRepository.save(new Tool("001DRILL", Tool.ToolStatus.IN_CIRCULATION, ToolCondition.GOOD, drill));
    Rental rental = rentalRepository.save(
        new Rental(Date.valueOf("2026-10-01"), Date.valueOf("2026-10-05"), Date.valueOf("2026-10-01"), null));
    reservationRepository.save(new ToolReservation(tool, rental));
    paymentRepository.save(new Payment(25, Date.valueOf("2026-09-30"), Time.valueOf("10:00:00"), customer, rental));
  }

  private String reviewsUrl() {
    return "/tool-types/" + drill.getId() + "/reviews";
  }

  private <T> ResponseEntity<T> saveReview(HttpHeaders headers, Integer rating, String comment, Class<T> type) {
    return client.exchange(reviewsUrl() + "/mine", HttpMethod.PUT,
        new HttpEntity<>(new ReviewDtos.Request(rating, comment), headers), type);
  }

  @Test
  public void testAnyoneCanReadReviews() {
    ResponseEntity<ReviewDtos.Summary> response = client.getForEntity(reviewsUrl(), ReviewDtos.Summary.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(0, response.getBody().count());
    assertTrue(response.getBody().reviews().isEmpty());
  }

  @Test
  public void testReadReviewsOfUnknownToolType() {
    ResponseEntity<ErrorResponseDto> response =
        client.getForEntity("/tool-types/" + Integer.MAX_VALUE + "/reviews", ErrorResponseDto.class);

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
  }

  @Test
  public void testMyReviewRequiresLogin() {
    ResponseEntity<String> response = client.getForEntity(reviewsUrl() + "/mine", String.class);

    assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
  }

  @Test
  public void testRenterCreatesUpdatesAndDeletesReview() {
    pickUpDrill(createCustomer("renter"));
    HttpHeaders renter = logIn("renter");

    ReviewDtos.Mine before = client.exchange(reviewsUrl() + "/mine", HttpMethod.GET, new HttpEntity<>(renter),
        ReviewDtos.Mine.class).getBody();
    assertTrue(before.canReview());
    assertNull(before.review());

    ResponseEntity<ReviewDtos.Response> created = saveReview(renter, 4, "Good drill", ReviewDtos.Response.class);
    assertEquals(HttpStatus.CREATED, created.getStatusCode());
    assertEquals("renter", created.getBody().authorUsername());

    ResponseEntity<ReviewDtos.Response> updated = saveReview(renter, 2, "", ReviewDtos.Response.class);
    assertEquals(HttpStatus.OK, updated.getStatusCode());
    assertEquals(created.getBody().id(), updated.getBody().id());

    ReviewDtos.Summary summary = client.getForEntity(reviewsUrl(), ReviewDtos.Summary.class).getBody();
    assertEquals(1, summary.count());
    assertEquals(2.0, summary.averageRating());
    assertNull(summary.reviews().get(0).comment());

    ResponseEntity<Void> deleted = client.exchange(reviewsUrl() + "/mine", HttpMethod.DELETE,
        new HttpEntity<>(renter), Void.class);
    assertEquals(HttpStatus.NO_CONTENT, deleted.getStatusCode());
    assertEquals(0, client.getForEntity(reviewsUrl(), ReviewDtos.Summary.class).getBody().count());
  }

  @Test
  public void testCustomerWhoDidNotRentCannotReview() {
    createCustomer("browser");
    HttpHeaders browser = logIn("browser");

    ReviewDtos.Mine mine = client.exchange(reviewsUrl() + "/mine", HttpMethod.GET, new HttpEntity<>(browser),
        ReviewDtos.Mine.class).getBody();
    ResponseEntity<ErrorResponseDto> response = saveReview(browser, 5, null, ErrorResponseDto.class);

    assertFalse(mine.canReview());
    assertEquals("You can't leave a review without having rented this tool", mine.reason());
    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(List.of("You can't leave a review without having rented this tool"), response.getBody().getErrors());
  }

  @Test
  public void testEmployeeWithoutCustomerRoleCannotReview() {
    ResponseEntity<ErrorResponseDto> response = saveReview(authHeaders, 5, null, ErrorResponseDto.class);

    assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    assertEquals(List.of("Only customers can leave reviews"), response.getBody().getErrors());
  }

  @Test
  public void testInvalidRating() {
    pickUpDrill(createCustomer("renter"));

    ResponseEntity<ErrorResponseDto> response = saveReview(logIn("renter"), 6, null, ErrorResponseDto.class);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals(List.of("Rating must be between 1 and 5"), response.getBody().getErrors());
  }
}
