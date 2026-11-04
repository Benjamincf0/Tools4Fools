package ca.mcgill.ecse321.hardwarestoremanagement.exception;

import org.springframework.http.HttpStatus;

public class HardwareStoreException extends RuntimeException {
    private final HttpStatus status;

    public HardwareStoreException(final HttpStatus status, final String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
