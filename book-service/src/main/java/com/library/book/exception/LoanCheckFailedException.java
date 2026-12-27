package com.library.book.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class LoanCheckFailedException extends ResponseStatusException {

    public LoanCheckFailedException(Throwable cause) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "Can't check if the book is on loan, try again later", cause);
    }
}
