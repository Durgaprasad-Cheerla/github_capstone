package org.example.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.example.config.AppConfig;
import org.example.domain.Book;
import org.example.persistence.FileBookRepository;
import org.example.persistence.JsonFileStore;
import org.example.service.BookService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BooksApiIntegrationTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @TempDir
    Path tempDir;

    private HttpServer server;

    private URI baseUrl() {
        int port = server.getAddress().getPort();
        return URI.create("http://" + AppConfig.HOST + ":" + port);
    }

    private void startServer() throws Exception {
        AppConfig cfg = new AppConfig(0, tempDir);
        FileBookRepository repo = new FileBookRepository(new JsonFileStore(cfg.dataFile()));
        repo.verifyStartup();
        server = HttpServerBootstrap.start(cfg, new BookService(repo));
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void getBooksInitiallyEmpty() throws Exception {
        startServer();

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest req = HttpRequest.newBuilder(baseUrl().resolve("/api/books"))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();

        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, resp.statusCode());
        assertTrue(resp.headers().firstValue("content-type").orElse("").contains("application/json"));
        List<Book> books = MAPPER.readValue(resp.body(), new TypeReference<>() { });
        assertEquals(0, books.size());
    }

    @Test
    void postBooksCreatesAndReturns201() throws Exception {
        startServer();

        HttpClient client = HttpClient.newHttpClient();
        String body = MAPPER.writeValueAsString(Map.of(
                "title", "Dune",
                "author", "Frank Herbert",
                "status", "TO_READ"
        ));

        HttpRequest req = HttpRequest.newBuilder(baseUrl().resolve("/api/books"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertEquals(201, resp.statusCode());
        Book created = MAPPER.readValue(resp.body(), Book.class);
        assertNotNull(created.id());
        assertEquals("Dune", created.title());
    }

    @Test
    void postBooksValidationErrorReturns400WithFieldErrors() throws Exception {
        startServer();

        HttpClient client = HttpClient.newHttpClient();
        String body = MAPPER.writeValueAsString(Map.of(
                "title", " ",
                "author", " ",
                "status", ""
        ));

        HttpRequest req = HttpRequest.newBuilder(baseUrl().resolve("/api/books"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
        assertEquals(400, resp.statusCode());

        Map<String, Object> err = MAPPER.readValue(resp.body(), new TypeReference<>() { });
        assertEquals("VALIDATION", err.get("error"));
        assertNotNull(err.get("fieldErrors"));
    }

    @Test
    void putStatusUpdatesBook() throws Exception {
        startServer();

        HttpClient client = HttpClient.newHttpClient();

        // create
        String createBody = MAPPER.writeValueAsString(Map.of(
                "title", "Dune",
                "author", "Frank Herbert",
                "status", "TO_READ"
        ));
        HttpResponse<String> createdResp = client.send(
                HttpRequest.newBuilder(baseUrl().resolve("/api/books"))
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(createBody))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        Book created = MAPPER.readValue(createdResp.body(), Book.class);

        // update status
        String updateBody = MAPPER.writeValueAsString(Map.of("status", "FINISHED"));
        HttpRequest updateReq = HttpRequest.newBuilder(baseUrl().resolve("/api/books/" + created.id() + "/status"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(updateBody))
                .build();

        HttpResponse<String> updateResp = client.send(updateReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, updateResp.statusCode());
        Book updated = MAPPER.readValue(updateResp.body(), Book.class);
        assertEquals(UUID.fromString(created.id().toString()), updated.id());
        assertEquals("FINISHED", updated.status().name());
    }

    @Test
    void putStatusForUnknownIdReturns404() throws Exception {
        startServer();

        HttpClient client = HttpClient.newHttpClient();
        String updateBody = MAPPER.writeValueAsString(Map.of("status", "FINISHED"));

        HttpRequest updateReq = HttpRequest.newBuilder(baseUrl().resolve("/api/books/" + UUID.randomUUID() + "/status"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(updateBody))
                .build();

        HttpResponse<String> updateResp = client.send(updateReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(404, updateResp.statusCode());
        Map<String, Object> err = MAPPER.readValue(updateResp.body(), new TypeReference<>() { });
        assertEquals("NOT_FOUND", err.get("error"));
    }
}
