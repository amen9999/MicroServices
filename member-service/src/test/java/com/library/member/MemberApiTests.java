package com.library.member;

import com.library.member.repository.LoanRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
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

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@Import(PostgresContainer.class)
class MemberApiTests {

    static final FakeBookService bookService = new FakeBookService();

    @Autowired
    MockMvcTester mvc;

    @Autowired
    LoanRepository loans;

    @Autowired
    CircuitBreakerRegistry circuitBreakers;

    @DynamicPropertySource
    static void useTheFakeBookService(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.book-service[0].uri", bookService::url);
    }

    @BeforeEach
    void reset() {
        bookService.reset();
        loans.deleteAll();
        circuitBreaker().reset();
    }

    @Test
    void listsAndFindsMembers() {
        assertThat(mvc.get().uri("/members")).hasStatusOk()
                .bodyJson().extractingPath("$[0].name").isEqualTo("Amen");
        assertThat(mvc.get().uri("/members/999")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void addsAMemberOnlyOnce() {
        String json = """
                {"name": "Ines", "email": "ines@example.com"}""";
        assertThat(post("/members", json)).hasStatus(HttpStatus.CREATED);
        assertThat(post("/members", json)).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void refusesAWrongEmail() {
        assertThat(post("/members", """
                {"name": "Ines", "email": "not an email"}""")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void borrowsAndReturnsABook() {
        assertThat(borrow(1, 5)).hasStatus(HttpStatus.CREATED)
                .bodyJson().extractingPath("$.bookTitle").isEqualTo("Book 5");
        assertThat(borrow(2, 5)).hasStatus(HttpStatus.CONFLICT);

        long loanId = loans.findByMemberIdOrderById(1L).getFirst().getId();
        assertThat(mvc.delete().uri("/members/2/loans/" + loanId)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(mvc.delete().uri("/members/1/loans/" + loanId)).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(borrow(2, 5)).hasStatus(HttpStatus.CREATED);
    }

    @Test
    void tellsBookServiceIfABookIsOnLoan() {
        assertThat(mvc.get().uri("/internal/loans/books/5")).hasStatusOk()
                .bodyJson().extractingPath("$.onLoan").isEqualTo(false);
        borrow(1, 5);
        assertThat(mvc.get().uri("/internal/loans/books/5")).hasStatusOk()
                .bodyJson().extractingPath("$.onLoan").isEqualTo(true);
    }

    @Test
    void lendsABookOnceWhenAskedAtTheSameTime() throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            Callable<Integer> request = () -> borrow(1, 7).getResponse().getStatus();
            List<Integer> statuses = executor.invokeAll(Collections.nCopies(8, request)).stream()
                    .map(MemberApiTests::result).toList();

            assertThat(statuses).containsOnlyOnce(201);
            assertThat(statuses).filteredOn(status -> status == 409).hasSize(7);
        }
    }

    @Test
    void missingMemberOrBookIsNotFound() {
        assertThat(borrow(999, 1)).hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.detail").isEqualTo("Member 999 not found");
        assertThat(bookService.calls).hasValue(0);

        assertThat(borrow(1, 999)).hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.detail").isEqualTo("Book 999 not found");
        assertThat(bookService.calls).as("a missing book is not tried again").hasValue(1);
    }

    @Test
    void triesAgainAfterAFailure() {
        bookService.failuresLeft = 2;

        assertThat(borrow(1, 1)).hasStatus(HttpStatus.CREATED);
        assertThat(bookService.calls).hasValue(3);
    }

    @Test
    void stopsWaitingForASlowBookService() {
        bookService.delayMillis = 5_000;
        long start = System.nanoTime();

        assertThat(borrow(1, 1)).hasStatus(HttpStatus.SERVICE_UNAVAILABLE);
        // 3 tries of 2 seconds at most, instead of 3 x 5 seconds
        assertThat((System.nanoTime() - start) / 1_000_000).isLessThan(9_000);
    }

    @Test
    void opensTheCircuitWhenBookServiceKeepsFailing() {
        bookService.failuresLeft = Integer.MAX_VALUE;

        assertThat(borrow(1, 1)).hasStatus(HttpStatus.SERVICE_UNAVAILABLE)
                .bodyJson().extractingPath("$.detail").asString().contains("book service is unavailable");
        assertThat(borrow(1, 1)).hasStatus(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.OPEN);

        int callsBefore = bookService.calls.get();
        assertThat(borrow(1, 1)).hasStatus(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(bookService.calls).as("an open circuit does not call book-service").hasValue(callsBefore);

        assertThat(mvc.get().uri("/members/1/loans")).as("the rest still works").hasStatusOk();
    }

    @Test
    void forgetsAnOldOutage() throws Exception {
        bookService.failuresLeft = 3;
        assertThat(borrow(1, 1)).hasStatus(HttpStatus.SERVICE_UNAVAILABLE);

        Thread.sleep(11_000);
        for (int book = 1; book <= 3; book++) {
            assertThat(borrow(1, book)).hasStatus(HttpStatus.CREATED);
        }
        assertThat(circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    private CircuitBreaker circuitBreaker() {
        return circuitBreakers.circuitBreaker("book-service");
    }

    private MvcTestResult borrow(long memberId, long bookId) {
        return post("/members/" + memberId + "/loans", "{\"bookId\": " + bookId + "}");
    }

    private MvcTestResult post(String uri, String json) {
        return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private static Integer result(Future<Integer> future) {
        try {
            return future.get();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
