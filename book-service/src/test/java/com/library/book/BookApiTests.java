package com.library.book;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@Transactional
class BookApiTests {

    @Autowired
    MockMvcTester mvc;

    @Test
    void listsTheSampleBooks() {
        assertThat(mvc.get().uri("/books")).hasStatusOk()
                .bodyJson().extractingPath("$.length()").isEqualTo(10);
    }

    @Test
    void keepsAccents() {
        assertThat(mvc.get().uri("/books/2")).hasStatusOk()
                .bodyJson().extractingPath("$.title").isEqualTo("L'Étranger");
    }

    @Test
    void missingBookIsNotFound() {
        assertThat(mvc.get().uri("/books/999")).hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.detail").isEqualTo("Book 999 not found");
    }

    @Test
    void addsABook() {
        MvcTestResult result = post("""
                {"title": "Dune", "author": "Frank Herbert"}""");

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .bodyJson().extractingPath("$.id").isNotNull();
        assertThat(mvc.get().uri("/books"))
                .bodyJson().extractingPath("$[*].title").asArray().contains("Dune");
    }

    @Test
    void anIdInTheRequestCannotOverwriteABook() {
        assertThat(post("""
                {"id": 1, "title": "Dune", "author": "Frank Herbert"}""")).hasStatus(HttpStatus.CREATED);
        assertThat(mvc.get().uri("/books/1"))
                .bodyJson().extractingPath("$.title").isEqualTo("Le Petit Prince");
    }

    @Test
    void refusesABookWithoutTitle() {
        assertThat(post("""
                {"title": " ", "author": "Frank Herbert"}""")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void deletesABook() {
        assertThat(mvc.delete().uri("/books/3")).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(mvc.get().uri("/books/3")).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(mvc.delete().uri("/books/3")).hasStatus(HttpStatus.NOT_FOUND);
    }

    private MvcTestResult post(String json) {
        return mvc.post().uri("/books").contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }
}
