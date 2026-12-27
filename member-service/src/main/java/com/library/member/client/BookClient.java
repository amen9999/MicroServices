package com.library.member.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Calls book-service. Its address comes from Eureka. */
@FeignClient(name = "book-service")
public interface BookClient {

    @GetMapping("/books/{id}")
    Book getBook(@PathVariable("id") Long id);
}
