package com.example.member_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "book-service") // Nom exact dans Eureka
public interface BookClient {
    @GetMapping("/books/{id}")
    Object getBookById(@PathVariable("id") Long id);
}