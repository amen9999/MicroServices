package com.library.member.service;

import com.library.member.client.Book;
import com.library.member.client.BookCatalog;
import com.library.member.entity.Loan;
import com.library.member.exception.ConflictException;
import com.library.member.exception.NotFoundException;
import com.library.member.repository.LoanRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LoanService {

    private final LoanRepository loans;
    private final MemberService members;
    private final BookCatalog catalog;

    public LoanService(LoanRepository loans, MemberService members, BookCatalog catalog) {
        this.loans = loans;
        this.members = members;
        this.catalog = catalog;
    }

    public List<Loan> findByMember(Long memberId) {
        members.find(memberId);
        return loans.findByMemberIdOrderById(memberId);
    }

    public boolean isOnLoan(Long bookId) {
        return loans.existsByBookId(bookId);
    }

    public Loan borrow(Long memberId, Long bookId) {
        members.find(memberId);
        Book book = catalog.getBook(bookId);
        if (loans.existsByBookId(bookId)) {
            throw alreadyOnLoan(bookId);
        }
        try {
            return loans.save(new Loan(memberId, book.id(), book.title()));
        } catch (DataIntegrityViolationException e) {
            // Two members asked for the same book at the same time
            throw alreadyOnLoan(bookId);
        }
    }

    public void giveBack(Long memberId, Long loanId) {
        Loan loan = loans.findByIdAndMemberId(loanId, memberId)
                .orElseThrow(() -> new NotFoundException("Member " + memberId + " has no loan " + loanId));
        loans.delete(loan);
    }

    private static ConflictException alreadyOnLoan(Long bookId) {
        return new ConflictException("Book " + bookId + " is already on loan");
    }
}
