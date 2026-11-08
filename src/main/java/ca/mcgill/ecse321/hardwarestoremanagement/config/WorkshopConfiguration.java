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

  /** Explicit local demonstration mode; does not charge money. */
  @Bean
  @Profile("demo-payments")
  public WorkshopPaymentGateway demoWorkshopPayments() {
    return (token, amount) -> {
      if (!"demo-approved".equals(token))
        throw new HardwareStoreException(HttpStatus.PAYMENT_REQUIRED, "Demo payment declined");
    };
  }

  @Bean
  @Profile("!demo-payments")
  public WorkshopPaymentGateway unavailableWorkshopPayments() {
    return (token, amount) -> {
      throw new HardwareStoreException(
          HttpStatus.SERVICE_UNAVAILABLE, "Payment provider is not configured");
    };
  }
}
