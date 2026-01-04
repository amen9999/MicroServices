package com.example.book_service.controller;

import com.example.book_service.entity.Book;
import com.example.book_service.repository.BookRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/books")
public class BookController {

    private final BookRepository repository;

    // Cette variable permet de voir quel port répond (utile pour la démo)
    @Value("${server.port}")
    private String port;

    public BookController(BookRepository repository) {
        this.repository = repository;
    }

    // Lire tous les livres
    @GetMapping
    public List<Book> getAllBooks() {
        System.out.println("Requête reçue sur le port : " + port);
        return repository.findAll();
    }

    // Lire un livre par son ID
    @GetMapping("/{id}")
    public Book getBookById(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Livre non trouvé !"));
    }

    // Ajouter un nouveau livre
    @PostMapping
    public Book saveBook(@RequestBody Book book) {
        return repository.save(book);
    }

    // Supprimer un livre
    @DeleteMapping("/{id}")
    public void deleteBook(@PathVariable Long id) {
        repository.deleteById(id);
    }
}