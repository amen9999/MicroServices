package com.example.member_service.controller;

import com.example.member_service.client.BookClient;
import com.example.member_service.entity.Member;
import com.example.member_service.repository.MemberRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/members")
public class MemberController {

    private final MemberRepository repository;
    private final BookClient bookClient; // Votre interface Feign

    public MemberController(MemberRepository repository, BookClient bookClient) {
        this.repository = repository;
        this.bookClient = bookClient;
    }

    @GetMapping("/{id}/book/{bookId}")
    @CircuitBreaker(name = "bookService", fallbackMethod = "fallbackGetBook")
    public String getMemberAndBook(@PathVariable Long id, @PathVariable Long bookId) {
        Member m = repository.findById(id).get();
        Object book = bookClient.getBookById(bookId); // Appel Feign
        return "Membre: " + m.getName() + " a emprunté le livre: " + book.toString();
    }

    // MÉTHODE DE SECOURS : Appelée si book-service est en panne
    public String fallbackGetBook(Long id, Long bookId, Exception e) {
        return "Désolé, le service des livres est indisponible actuellement. Le membre " + id + " devra attendre.";
    }
}