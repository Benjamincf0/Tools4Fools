package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.AppliedDiscount;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Manager;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Payment;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class AppliedDiscountRepositoryTests {

  @Autowired
  private AppliedDiscountRepository appliedDiscountRepository;

  @Autowired
  private DiscountRepository discountRepository;

  @Autowired
  private PaymentRepository paymentRepository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    appliedDiscountRepository.deleteAll();
    discountRepository.deleteAll();
    paymentRepository.deleteAll();
  }

  @Test
  public void testCreateAppliedDiscount() {
    // Arrange
    Discount discount = discountRepository.save(new Discount());
    Payment payment = paymentRepository.save(new Payment());

    AppliedDiscount appliedDiscount = new AppliedDiscount(payment, discount);
    appliedDiscount = appliedDiscountRepository.save(appliedDiscount);

    // Read from database
    AppliedDiscount appliedDiscountFromDB =
      appliedDiscountRepository.findAppliedDiscountByKey(appliedDiscount.getKey());

    // Assertions
    assertNotNull(appliedDiscountFromDB);
    assertEquals(discount.getId(), appliedDiscountFromDB.getDiscount().getId());
    assertEquals(payment.getId(), appliedDiscountFromDB.getPayment().getId());
  }
}