package com.library.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

/** Answers 503 instead of 500 when a service can't be reached or is too slow. */
@RestControllerAdvice
public class ServiceDownHandler {

    private static final Logger log = LoggerFactory.getLogger(ServiceDownHandler.class);

    @ExceptionHandler(ResourceAccessException.class)
    ProblemDetail serviceDown(ResourceAccessException e) {
        log.warn("A service did not answer: {}", e.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "This service is unavailable, try again later");
    }
}
