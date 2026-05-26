package com.lms.exception;

/**
 * Thrown when a book renewal request violates business rules:
 * - Book is OVERDUE and beyond the renewal limit
 * - Book is already RETURNED
 * - Maximum renewal count exceeded
 */
public class RenewalNotAllowedException extends RuntimeException {

    public RenewalNotAllowedException(String message) {
        super(message);
    }
}
