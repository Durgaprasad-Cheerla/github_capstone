package org.example.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpPrincipal;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.example.persistence.BookRepository;
import org.example.service.NotFoundException;
import org.example.service.ValidationException;
import org.junit.jupiter.api.Test;

class JsonSupportTest {

    @Test
    void sendError_validation_mapsTo400WithFieldErrors() throws Exception {
        FakeExchange ex = new FakeExchange();
        ValidationException ve = new ValidationException("Validation failed", Map.of("title", "Title is required"));

        JsonSupport.sendError(ex, ve);

        assertEquals(400, ex.status);
        assertTrue(ex.headers.getFirst("Content-Type").startsWith("application/json"));
        String body = ex.bodyAsString();
        assertTrue(body.contains("\"error\":\"VALIDATION\""));
        assertTrue(body.contains("\"fieldErrors\""));
    }

    @Test
    void sendError_notFound_mapsTo404() throws Exception {
        FakeExchange ex = new FakeExchange();
        JsonSupport.sendError(ex, new NotFoundException("Book not found"));
        assertEquals(404, ex.status);
        assertTrue(ex.bodyAsString().contains("\"error\":\"NOT_FOUND\""));
    }

    @Test
    void sendError_persistenceException_mapsTo500Persistence() throws Exception {
        FakeExchange ex = new FakeExchange();
        JsonSupport.sendError(ex, new BookRepository.PersistenceException("disk full", new IOException("x")));
        assertEquals(500, ex.status);
        assertTrue(ex.bodyAsString().contains("\"error\":\"PERSISTENCE\""));
    }

    /** Minimal in-memory HttpExchange for JsonSupport tests. */
    static final class FakeExchange extends HttpExchange {
        final Headers headers = new Headers();
        final Headers requestHeaders = new Headers();
        final ByteArrayOutputStream responseBody = new ByteArrayOutputStream();
        int status;
        long length;

        @Override
        public Headers getRequestHeaders() {
            return requestHeaders;
        }

        @Override
        public Headers getResponseHeaders() {
            return headers;
        }

        @Override
        public URI getRequestURI() {
            return URI.create("http://localhost/");
        }

        @Override
        public String getRequestMethod() {
            return "GET";
        }

        @Override
        public HttpContext getHttpContext() {
            return null;
        }

        @Override
        public void close() { }

        @Override
        public InputStream getRequestBody() {
            return new ByteArrayInputStream(new byte[0]);
        }

        @Override
        public OutputStream getResponseBody() {
            return responseBody;
        }

        @Override
        public void sendResponseHeaders(int rCode, long responseLength) {
            this.status = rCode;
            this.length = responseLength;
        }

        @Override
        public InetSocketAddress getRemoteAddress() {
            return new InetSocketAddress(0);
        }

        @Override
        public InetSocketAddress getLocalAddress() {
            return new InetSocketAddress(0);
        }

        @Override
        public String getProtocol() {
            return "HTTP/1.1";
        }

        @Override
        public Object getAttribute(String name) {
            return null;
        }

        @Override
        public void setAttribute(String name, Object value) { }

        @Override
        public void setStreams(InputStream i, OutputStream o) { }

        @Override
        public HttpPrincipal getPrincipal() {
            return null;
        }

        @Override
        public int getResponseCode() {
            return status;
        }

        String bodyAsString() {
            return responseBody.toString(StandardCharsets.UTF_8);
        }
    }
}
