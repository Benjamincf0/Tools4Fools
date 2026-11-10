package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class DiscountRepositoryTests {

  @Autowired
  private DiscountRepository discountRepository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    discountRepository.deleteAll();
  }

  @Test
  public void testCreateDiscount() {
    // Arrange
    double percentageDiscount = 10.0;
    Discount discount = new Discount();
    discount.setPercentageDiscount(percentageDiscount);
    discount = discountRepository.save(discount);

    // Read from database
    Discount discountFromDB = discountRepository.findDiscountById(discount.getId());

    // Assertions
    assertNotNull(discountFromDB);
    assertEquals(percentageDiscount, discountFromDB.getPercentageDiscount());
  }
}