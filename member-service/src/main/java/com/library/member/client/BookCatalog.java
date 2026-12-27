package com.library.member.client;

import com.library.member.exception.BookServiceUnavailableException;
import com.library.member.exception.NotFoundException;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;

/**
 * Protects the calls to book-service: a failed call is tried again, and after too many failures the circuit
 * opens, so the next calls fail at once instead of waiting. The limits are in application.yml.
 */
@Component
public class BookCatalog {

    private final BookClient client;

    public BookCatalog(BookClient client) {
        this.client = client;
    }

    @Retry(name = "book-service", fallbackMethod = "explainFailure")
    @CircuitBreaker(name = "book-service")
    public Book getBook(Long id) {
        return client.getBook(id);
    }

    @SuppressWarnings("unused") // Called by Resilience4j when the last try has failed
    private Book explainFailure(Long id, Exception cause) {
        if (cause instanceof FeignException.NotFound) {
            throw new NotFoundException("Book " + id + " not found");
        }
        throw new BookServiceUnavailableException(cause);
    }
}
