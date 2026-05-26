package com.lms.exception;

/**
 * Thrown when a requested borrowed book record cannot be found.
 */
public class BookNotFoundException extends RuntimeException {

    public BookNotFoundException(String message) {
        super(message);
    }

    public BookNotFoundException(Long bookId, Long memberId) {
        super(String.format("No active borrow record found for bookId=%d and memberId=%d", bookId, memberId));
    }
}
