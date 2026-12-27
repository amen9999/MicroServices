package com.library.member.controller;

import com.library.member.dto.LoanRequest;
import com.library.member.entity.Loan;
import com.library.member.service.LoanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/members/{memberId}/loans")
@Tag(name = "Loans")
public class LoanController {

    private final LoanService service;

    public LoanController(LoanService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List the books that a member has now")
    public List<Loan> getLoans(@PathVariable Long memberId) {
        return service.findByMember(memberId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Borrow a book (calls book-service to check it)")
    public Loan borrow(@PathVariable Long memberId, @Valid @RequestBody LoanRequest request) {
        return service.borrow(memberId, request.bookId());
    }

    @DeleteMapping("/{loanId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Return a book")
    public void giveBack(@PathVariable Long memberId, @PathVariable Long loanId) {
        service.giveBack(memberId, loanId);
    }
}
