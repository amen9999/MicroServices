package com.library.book.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class BookOnLoanException extends ResponseStatusException {

    public BookOnLoanException(Long id) {
        super(HttpStatus.CONFLICT, "Book " + id + " is on loan and can't be deleted");
    }
}
