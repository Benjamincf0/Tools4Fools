package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import jakarta.validation.constraints.NotBlank;

public class LoginRequestDto {
  // Information required for login
  @NotBlank(message = "Username must not be blank")
  private String username;
  @NotBlank(message = "Password must not be blank")
  private String password;

  // Constructor

  public LoginRequestDto() {
  }

  // Getters and setters

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }
}
