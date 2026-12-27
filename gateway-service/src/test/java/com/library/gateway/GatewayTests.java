package com.library.gateway;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "eureka.client.enabled=false",
        "JWT_SECRET=a-secret-that-is-only-used-by-the-tests",
        "APP_USERNAME=librarian",
        "APP_PASSWORD=test-password",
        // Nothing listens on this port: member-service is down in these tests
        "spring.cloud.discovery.client.simple.instances.member-service[0].uri=http://127.0.0.1:1"
})
class GatewayTests {

    @LocalServerPort
    int port;

    @Autowired
    JwtEncoder encoder;

    final HttpClient client = HttpClient.newHttpClient();

    /** Takes the place of book-service: it answers with the path that it received. */
    @DynamicPropertySource
    static void useAFakeBookService(DynamicPropertyRegistry registry) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            byte[] body = ("book-service got " + exchange.getRequestURI()).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        registry.add("spring.cloud.discovery.client.simple.instances.book-service[0].uri",
                () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @Test
    void refusesRequestsWithoutAValidToken() throws Exception {
        assertThat(get("/books", null).statusCode()).isEqualTo(401);
        assertThat(get("/members", null).statusCode()).isEqualTo(401);
        assertThat(get("/books", "not-a-token").statusCode()).isEqualTo(401);
        assertThat(get("/books", token(Instant.now().minusSeconds(600))).statusCode()).as("expired").isEqualTo(401);
    }

    @Test
    void refusesAWrongPassword() throws Exception {
        assertThat(login("wrong").statusCode()).isEqualTo(401);
    }

    @Test
    void sendsRequestsWithATokenToTheService() throws Exception {
        HttpResponse<String> login = login("test-password");
        assertThat(login.statusCode()).isEqualTo(200);
        String token = JsonPath.read(login.body(), "$.accessToken");

        HttpResponse<String> response = get("/books/4?full=true", token);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("book-service got /books/4?full=true");
    }

    @Test
    void internalPathsAreNotReachable() throws Exception {
        String token = token(Instant.now().plusSeconds(600));

        assertThat(get("/internal/loans/books/1", token).statusCode()).isEqualTo(404);
    }

    @Test
    void theDocumentationIsPublic() throws Exception {
        assertThat(get("/docs/book-service", null).body()).isEqualTo("book-service got /v3/api-docs");
        assertThat(get("/swagger-ui/index.html", null).statusCode()).isEqualTo(200);
        assertThat(get("/v3/api-docs", null).body()).contains("/auth/login");
    }

    @Test
    void saysWhenAServiceIsDown() throws Exception {
        HttpResponse<String> response = get("/members", token(Instant.now().plusSeconds(600)));

        assertThat(response.statusCode()).as(response.body()).isEqualTo(503);
        assertThat(response.body()).contains("This service is unavailable");
    }

    private String token(Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder().subject("librarian")
                .issuedAt(expiresAt.minusSeconds(3600)).expiresAt(expiresAt).build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private HttpResponse<String> login(String password) throws Exception {
        String json = "{\"username\": \"librarian\", \"password\": \"" + password + "\"}";
        return client.send(request("/auth/login").header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        HttpRequest.Builder request = request(path);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }
}
