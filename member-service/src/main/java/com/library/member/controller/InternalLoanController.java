package com.library.member.controller;

import com.library.member.dto.LoanStatus;
import com.library.member.service.LoanService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Only for the other services: the gateway has no route to this path. */
@RestController
@RequestMapping("/internal/loans")
@Hidden
public class InternalLoanController {

    private final LoanService service;

    public InternalLoanController(LoanService service) {
        this.service = service;
    }

    @GetMapping("/books/{bookId}")
    public LoanStatus getLoanStatus(@PathVariable Long bookId) {
        return new LoanStatus(service.isOnLoan(bookId));
    }
}
