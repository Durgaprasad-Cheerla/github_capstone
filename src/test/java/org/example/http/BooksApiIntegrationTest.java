package org.example.http;

import org.example.domain.Book;
import org.example.domain.BookStatus;
import org.example.testsupport.TestAppFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class BooksApiIntegrationTest {

    @TempDir
    Path tempDir;

    private TestAppFactory.RunningApp app;

    @AfterEach
    void tearDown() {
        if (app != null) {
            app.stop();
        }
    }

    @Test
    @DisplayName("SCRUM-240 AC1/AC2: GET /api/books returns [] when empty")
    void getBooks_empty() throws Exception {
        app = TestAppFactory.start(tempDir);
        HttpClient client = HttpClient.newHttpClient();

        HttpRequest req = HttpRequest.newBuilder(URI.create(app.baseUrl() + "/api/books"))
                .GET()
                .build();
        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, res.statusCode());
        assertTrue(res.headers().firstValue("content-type").orElse("").contains("application/json"));
        assertEquals("[]", res.body().trim());
    }

    @Test
    @DisplayName("SCRUM-240 AC5: POST /api/books creates and GET returns it")
    void createBook_andList() throws Exception {
        app = TestAppFactory.start(tempDir);
        HttpClient client = HttpClient.newHttpClient();

        String payload = "{\"title\":\"Dune\",\"author\":\"Frank Herbert\",\"status\":\"TO_READ\"}";
        HttpRequest post = HttpRequest.newBuilder(URI.create(app.baseUrl() + "/api/books"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
        HttpResponse<String> postRes = client.send(post, HttpResponse.BodyHandlers.ofString());

        assertEquals(201, postRes.statusCode());
        assertTrue(postRes.body().contains("\"title\":\"Dune\""));

        HttpRequest get = HttpRequest.newBuilder(URI.create(app.baseUrl() + "/api/books"))
                .GET()
                .build();
        HttpResponse<String> getRes = client.send(get, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, getRes.statusCode());
        assertTrue(getRes.body().contains("\"status\":\"TO_READ\""));
    }

    @Test
    @DisplayName("SCRUM-240 AC5: POST /api/books returns 400 with fieldErrors on validation error")
    void createBook_validationError() throws Exception {
        app = TestAppFactory.start(tempDir);
        HttpClient client = HttpClient.newHttpClient();

        String payload = "{\"title\":\"\",\"author\":\"\",\"status\":\"TO_READ\"}";
        HttpRequest post = HttpRequest.newBuilder(URI.create(app.baseUrl() + "/api/books"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
        HttpResponse<String> postRes = client.send(post, HttpResponse.BodyHandlers.ofString());

        assertEquals(400, postRes.statusCode());
        assertTrue(postRes.body().contains("fieldErrors"));
        assertTrue(postRes.body().contains("title"));
        assertTrue(postRes.body().contains("author"));
    }

    @Test
    @DisplayName("SCRUM-240 AC6: PUT /api/books/{id}/status updates status")
    void updateStatus_movesBook() throws Exception {
        app = TestAppFactory.start(tempDir);
        HttpClient client = HttpClient.newHttpClient();

        String create = "{\"title\":\"Book\",\"author\":\"Me\",\"status\":\"TO_READ\"}";
        HttpRequest post = HttpRequest.newBuilder(URI.create(app.baseUrl() + "/api/books"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(create))
                .build();
        HttpResponse<String> postRes = client.send(post, HttpResponse.BodyHandlers.ofString());
        assertEquals(201, postRes.statusCode());

        String id = postRes.body().replaceAll(".*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");
        assertFalse(id.isBlank());

        String update = "{\"status\":\"FINISHED\"}";
        HttpRequest put = HttpRequest.newBuilder(URI.create(app.baseUrl() + "/api/books/" + id + "/status"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(update))
                .build();
        HttpResponse<String> putRes = client.send(put, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, putRes.statusCode());
        assertTrue(putRes.body().contains("\"status\":\"FINISHED\""));

        HttpRequest get = HttpRequest.newBuilder(URI.create(app.baseUrl() + "/api/books"))
                .GET()
                .build();
        HttpResponse<String> getRes = client.send(get, HttpResponse.BodyHandlers.ofString());
        assertTrue(getRes.body().contains("\"id\":\"" + id + "\""));
        assertTrue(getRes.body().contains("\"status\":\"FINISHED\""));
    }

    @Test
    @DisplayName("SCRUM-240: PUT /api/books/{id}/status returns 404 when id not found")
    void updateStatus_notFound() throws Exception {
        app = TestAppFactory.start(tempDir);
        HttpClient client = HttpClient.newHttpClient();

        String update = "{\"status\":\"FINISHED\"}";
        HttpRequest put = HttpRequest.newBuilder(URI.create(app.baseUrl() + "/api/books/missing/status"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(update))
                .build();
        HttpResponse<String> res = client.send(put, HttpResponse.BodyHandlers.ofString());

        assertEquals(404, res.statusCode());
        assertTrue(res.body().contains("NOT_FOUND"));
    }

    @Test
    @DisplayName("SCRUM-240: GET / returns HTML")
    void getRoot_returnsHtml() throws Exception {
        app = TestAppFactory.start(tempDir);
        HttpClient client = HttpClient.newHttpClient();

        HttpRequest req = HttpRequest.newBuilder(URI.create(app.baseUrl() + "/"))
                .GET()
                .build();
        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, res.statusCode());
        String ct = res.headers().firstValue("content-type").orElse("");
        // Expected to be text/html; charset=utf-8
        assertTrue(ct.contains("text/html"), "Expected text/html but was: " + ct);
        assertTrue(res.body().contains("Personal Reading Shelf"));
    }
}
