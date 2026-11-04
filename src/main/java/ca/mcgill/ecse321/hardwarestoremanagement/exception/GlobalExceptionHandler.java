package ca.mcgill.ecse321.hardwarestoremanagement.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(HardwareStoreException.class)
    public ResponseEntity<String> handle(HardwareStoreException e) {
        return ResponseEntity.status(e.getStatus()).body(e.getMessage());
    }
}
