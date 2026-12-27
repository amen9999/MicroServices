package com.library.book;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@Import(PostgresContainer.class)
@Transactional
class BookApiTests {

    static volatile int memberServiceStatus;
    static volatile boolean onLoan;

    @Autowired
    MockMvcTester mvc;

    /** Takes the place of member-service. */
    @DynamicPropertySource
    static void useAFakeMemberService(DynamicPropertyRegistry registry) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/internal/loans/books/3", exchange -> {
            byte[] body = ("{\"onLoan\": " + onLoan + "}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(memberServiceStatus, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        registry.add("spring.cloud.discovery.client.simple.instances.member-service[0].uri",
                () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @BeforeEach
    void reset() {
        memberServiceStatus = 200;
        onLoan = false;
    }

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

    @Test
    void keepsABookThatIsOnLoan() {
        onLoan = true;

        assertThat(mvc.delete().uri("/books/3")).hasStatus(HttpStatus.CONFLICT)
                .bodyJson().extractingPath("$.detail").isEqualTo("Book 3 is on loan and can't be deleted");
        assertThat(mvc.get().uri("/books/3")).hasStatusOk();
    }

    @Test
    void keepsTheBookWhenLoansCannotBeChecked() {
        memberServiceStatus = 500;

        assertThat(mvc.delete().uri("/books/3")).hasStatus(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(mvc.get().uri("/books/3")).hasStatusOk();
    }

    private MvcTestResult post(String json) {
        return mvc.post().uri("/books").contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }
}
