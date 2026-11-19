package ca.mcgill.ecse321.hardwarestoremanagement.config;

import static org.junit.jupiter.api.Assertions.*;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import org.junit.jupiter.api.Test;

class WorkshopPaymentTests {
  @Test
  void defaultSimulationAcceptsApprovedTokenAndRejectsDeclinedToken() {
    var gateway = new WorkshopConfiguration().workshopPayments();
    assertDoesNotThrow(() -> gateway.pay("sim-approved", 40));
    assertDoesNotThrow(() -> gateway.pay("demo-approved", 40));
    assertDoesNotThrow(() -> gateway.refund(40));
    assertEquals(
        402,
        assertThrows(HardwareStoreException.class, () -> gateway.pay("sim-declined", 40))
            .getStatus()
            .value());
  }

  @Test
  void invalidAmountsCannotBeApproved() {
    var gateway = new WorkshopConfiguration().workshopPayments();
    assertThrows(HardwareStoreException.class, () -> gateway.pay("sim-approved", Double.NaN));
    assertThrows(HardwareStoreException.class, () -> gateway.pay("sim-approved", -1));
  }
}
