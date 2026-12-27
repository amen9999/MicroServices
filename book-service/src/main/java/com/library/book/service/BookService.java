package com.library.book.service;

import com.library.book.client.LoanClient;
import com.library.book.dto.BookRequest;
import com.library.book.entity.Book;
import com.library.book.exception.BookNotFoundException;
import com.library.book.exception.BookOnLoanException;
import com.library.book.exception.LoanCheckFailedException;
import com.library.book.repository.BookRepository;
import feign.FeignException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BookService {

    private final BookRepository books;
    private final LoanClient loans;

    public BookService(BookRepository books, LoanClient loans) {
        this.books = books;
        this.loans = loans;
    }

    public List<Book> findAll() {
        return books.findAll(Sort.by("id"));
    }

    public Book find(Long id) {
        return books.findById(id).orElseThrow(() -> new BookNotFoundException(id));
    }

    public Book add(BookRequest request) {
        return books.save(new Book(request.title(), request.author()));
    }

    /** If member-service doesn't answer, the book is kept: it could be on loan. */
    public void delete(Long id) {
        Book book = find(id);
        if (isOnLoan(id)) {
            throw new BookOnLoanException(id);
        }
        books.delete(book);
    }

    private boolean isOnLoan(Long id) {
        try {
            return loans.getLoanStatus(id).onLoan();
        } catch (FeignException e) {
            throw new LoanCheckFailedException(e);
        }
    }
}
