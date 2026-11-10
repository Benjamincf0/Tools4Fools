package ca.mcgill.ecse321.hardwarestoremanagement.repository;

import ca.mcgill.ecse321.hardwarestoremanagement.model.EligibleToolType;
import ca.mcgill.ecse321.hardwarestoremanagement.model.Discount;
import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ActiveProfiles("test")
@SpringBootTest
public class EligibleToolTypeRepositoryTests {

  @Autowired
  private EligibleToolTypeRepository eligibleToolTypeRepository;

  @Autowired
  private DiscountRepository discountRepository;

  @Autowired
  private ToolTypeRepository toolTypeRepository;

  @BeforeEach
  @AfterEach
  public void clearDatabase() {
    eligibleToolTypeRepository.deleteAll();
    discountRepository.deleteAll();
    toolTypeRepository.deleteAll();
  }

  @Test
  public void testCreateEligibleToolType() {
    // Arrange
    Discount discount = discountRepository.save(new Discount());
    ToolType toolType = toolTypeRepository.save(new ToolType());

    EligibleToolType eligibleToolType = new EligibleToolType(discount, toolType);
    eligibleToolType = eligibleToolTypeRepository.save(eligibleToolType);

    // Read from database
    EligibleToolType eligibleToolTypeFromDB =
      eligibleToolTypeRepository.findEligibleToolTypeByKey(eligibleToolType.getKey());

    // Assertions
    assertNotNull(eligibleToolTypeFromDB);
    assertEquals(discount.getId(), eligibleToolTypeFromDB.getDiscount().getId());
    assertEquals(toolType.getId(), eligibleToolTypeFromDB.getToolType().getId());
  }
}