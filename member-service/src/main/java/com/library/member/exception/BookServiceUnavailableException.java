package com.library.member.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class BookServiceUnavailableException extends ResponseStatusException {

    public BookServiceUnavailableException(Throwable cause) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "The book service is unavailable, try again later", cause);
    }
}
