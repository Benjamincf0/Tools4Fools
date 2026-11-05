package ca.mcgill.ecse321.hardwarestoremanagement.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonCreator;

public class ErrorResponseDto {

  private List<String> errors;

  // Without this, Jackson builds the DTO through its List constructor when reading JSON.
  @JsonCreator
  public ErrorResponseDto() {
  }

  public ErrorResponseDto(List<String> errors) {
    this.errors = errors;
  }

  public List<String> getErrors() {
    return errors;
  }
}
