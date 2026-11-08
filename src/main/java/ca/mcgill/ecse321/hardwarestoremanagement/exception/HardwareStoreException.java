package ca.mcgill.ecse321.hardwarestoremanagement.exception;

import java.util.List;

import org.springframework.http.HttpStatus;

public class HardwareStoreException extends RuntimeException {

  private final HttpStatus status;
  private final List<String> errors;

  public HardwareStoreException(HttpStatus status, String error) {
    this(status, List.of(error));
  }

  public HardwareStoreException(HttpStatus status, List<String> errors) {
    super(String.join("; ", errors));
    this.status = status;
    this.errors = List.copyOf(errors);
  }

  public HttpStatus getStatus() {
    return status;
  }

  public List<String> getErrors() {
    return errors;
  }
}
