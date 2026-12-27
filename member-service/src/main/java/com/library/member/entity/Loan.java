package com.library.member.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.Instant;

/**
 * A book that a member has now. It is deleted when the book is returned.
 */
@Entity
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long memberId;

    /** Id in the database of book-service. Unique, because a book can only be lent once at a time. */
    @Column(nullable = false, unique = true)
    private Long bookId;

    /** Copied here, so that loans can be listed when book-service is down. */
    @Column(nullable = false)
    private String bookTitle;

    @Column(nullable = false)
    private Instant borrowedAt;

    protected Loan() {
        // Needed by JPA
    }

    public Loan(Long memberId, Long bookId, String bookTitle) {
        this.memberId = memberId;
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.borrowedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getBookId() {
        return bookId;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public Instant getBorrowedAt() {
        return borrowedAt;
    }
}
