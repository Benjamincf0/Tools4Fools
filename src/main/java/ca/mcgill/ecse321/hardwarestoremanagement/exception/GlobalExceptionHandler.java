package ca.mcgill.ecse321.hardwarestoremanagement.exception;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import ca.mcgill.ecse321.hardwarestoremanagement.dto.ErrorResponseDto;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(HardwareStoreException.class)
  public ResponseEntity<ErrorResponseDto> handleHardwareStoreException(HardwareStoreException e) {
    return ResponseEntity.status(e.getStatus()).body(new ErrorResponseDto(e.getErrors()));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponseDto> handleUnreadableBody(HttpMessageNotReadableException e) {
    return ResponseEntity.badRequest().body(new ErrorResponseDto(List.of("Request body is missing or malformed")));
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponseDto> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
    return ResponseEntity.badRequest().body(new ErrorResponseDto(List.of("Invalid value for " + e.getName())));
  }

  @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponseDto> handleValidation(org.springframework.web.bind.MethodArgumentNotValidException e) {
    return ResponseEntity.badRequest().body(new ErrorResponseDto(List.of("Invalid request fields")));
  }

  @ExceptionHandler(org.springframework.web.multipart.support.MissingServletRequestPartException.class)
  public ResponseEntity<ErrorResponseDto> handleMissingPart(org.springframework.web.multipart.support.MissingServletRequestPartException e) {
    return ResponseEntity.badRequest().body(new ErrorResponseDto(List.of("Missing file: " + e.getRequestPartName())));
  }

  @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
  public ResponseEntity<ErrorResponseDto> handleTooLarge(org.springframework.web.multipart.MaxUploadSizeExceededException e) {
    return ResponseEntity.status(413).body(new ErrorResponseDto(List.of("File must be 5 MB or smaller")));
  }

  @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
  public ResponseEntity<ErrorResponseDto> handleConflict(org.springframework.dao.DataIntegrityViolationException e) {
    return ResponseEntity.status(409).body(new ErrorResponseDto(List.of("Request conflicts with existing data")));
  }

}
