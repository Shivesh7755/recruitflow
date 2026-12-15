package com.jpitstaffing.recruitflow.exception;

/** Thrown when a record would duplicate an existing one, e.g. same e-mail or same post URL (HTTP 409). */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
