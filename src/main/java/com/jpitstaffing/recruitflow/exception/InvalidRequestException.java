package com.jpitstaffing.recruitflow.exception;

/** Thrown when a request is well-formed JSON but breaks a business rule (HTTP 400). */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
