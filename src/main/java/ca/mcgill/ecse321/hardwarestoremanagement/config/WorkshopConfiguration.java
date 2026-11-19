package ca.mcgill.ecse321.hardwarestoremanagement.config;

import ca.mcgill.ecse321.hardwarestoremanagement.exception.HardwareStoreException;
import ca.mcgill.ecse321.hardwarestoremanagement.service.WorkshopPaymentGateway;
import java.time.Clock;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;

@Configuration
public class WorkshopConfiguration {
  @Bean
  public Clock workshopClock() {
    return Clock.system(java.time.ZoneId.of("America/Toronto"));
  }

  /** Course simulation: confirms a test payment without charging real money. */
  @Bean
  public WorkshopPaymentGateway workshopPayments() {
    return new WorkshopPaymentGateway() {
      public void pay(String token, double amount) {
        if (!Double.isFinite(amount) || amount < 0)
          throw new HardwareStoreException(HttpStatus.BAD_REQUEST, "Payment amount is invalid");
        // Keep the original demo token accepted for existing test drivers and clients.
        if (!"sim-approved".equals(token) && !"demo-approved".equals(token))
          throw new HardwareStoreException(HttpStatus.PAYMENT_REQUIRED, "Simulated payment declined");
      }

      /** Simulated refunds always succeed. */
      public void refund(double amount) {}
    };
  }
}
