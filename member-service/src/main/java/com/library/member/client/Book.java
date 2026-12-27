package com.library.member.client;

/** What member-service needs to know about a book. */
public record Book(Long id, String title, String author) {
}
