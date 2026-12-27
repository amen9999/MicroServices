package com.library.book.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Calls member-service, which knows the loans. Its address comes from Eureka. */
@FeignClient(name = "member-service")
public interface LoanClient {

    @GetMapping("/internal/loans/books/{bookId}")
    LoanStatus getLoanStatus(@PathVariable("bookId") Long bookId);
}
