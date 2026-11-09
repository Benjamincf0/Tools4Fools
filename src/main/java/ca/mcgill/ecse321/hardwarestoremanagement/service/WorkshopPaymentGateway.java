package ca.mcgill.ecse321.hardwarestoremanagement.service;

/** Payment provider boundary. Tokens must never contain card details or be logged. */
public interface WorkshopPaymentGateway {
  void pay(String token, double amount);
}
