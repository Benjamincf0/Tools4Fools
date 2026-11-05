package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import ca.mcgill.ecse321.hardwarestoremanagement.model.Account;

public class LoginResponseDto {
  // Fields the response may include (NO PASSWORD FIELD)

  private int id;
  private String username;

  // Constructors

  public LoginResponseDto() {
  }

  public LoginResponseDto(Account account) {
    this.id = account.getId();
    this.username = account.getUsername();
  }

  // Only getters (Server side creation, no user input)

  public int getId() {
    return id;
  }

  public String getUsername() {
    return username;
  }
}
