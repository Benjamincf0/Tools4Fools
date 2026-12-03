package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;

import ca.mcgill.ecse321.hardwarestoremanagement.model.ToolCondition;
import tools.jackson.databind.json.JsonMapper;

/** Reads request bodies with the application's JSON settings, the same way the controllers do. */
@JsonTest
public class ToolConditionEntryDtoTests {

  @Autowired
  private JsonMapper mapper;

  @Test
  public void testCheckoutBodyWithoutNeedsRepair() {
    // What the checkout page sends: the repair checkbox only exists on returns.
    String json = "{\"datePickedUp\":\"2026-12-02\",\"tools\":[{\"toolId\":5,\"condition\":\"NEW\",\"notes\":\"\"}]}";

    ToolCheckoutRequestDto request = mapper.readValue(json, ToolCheckoutRequestDto.class);

    ToolConditionEntryDto entry = request.getTools().get(0);
    assertEquals(5, entry.getToolId());
    assertEquals(ToolCondition.NEW, entry.getCondition());
    assertFalse(entry.isNeedsRepair());
  }

  @Test
  public void testReturnBodyWithNeedsRepair() {
    String json = "{\"dateReturned\":\"2026-12-03\",\"tools\":[{\"toolId\":5,\"condition\":\"DAMAGED\","
        + "\"notes\":\"Cracked handle\",\"needsRepair\":true}]}";

    ToolReturnRequestDto request = mapper.readValue(json, ToolReturnRequestDto.class);

    assertTrue(request.getTools().get(0).isNeedsRepair());
  }
}
