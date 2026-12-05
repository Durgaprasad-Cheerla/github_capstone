package org.example.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.example.service.BookService;

/** Handles PUT /api/books/{id}/status. */
public class BookStatusHandler implements HttpHandler {
    private static final Pattern PATH = Pattern.compile("^/api/books/([^/]+)/status/?$");
    private final BookService service;

    /**
     * Creates the handler.
     *
     * @param service book service
     */
    public BookStatusHandler(BookService service) {
        this.service = service;
    }

    /**
     * Handles status update requests.
     *
     * @param ex exchange
     * @throws IOException on I/O failure
     */
    @Override
    public void handle(HttpExchange ex) throws IOException {
        try {
            if (!"PUT".equals(ex.getRequestMethod())) {
                ex.getResponseHeaders().set("Allow", "PUT");
                JsonSupport.send(ex, 405, ErrorResponse.of("METHOD_NOT_ALLOWED", "Method not allowed"));
                return;
            }
            Matcher m = PATH.matcher(ex.getRequestURI().getPath());
            if (!m.matches()) {
                JsonSupport.send(ex, 404, ErrorResponse.of("NOT_FOUND", "Book not found"));
                return;
            }
            UUID id;
            try {
                id = UUID.fromString(m.group(1));
            } catch (IllegalArgumentException e) {
                JsonSupport.send(ex, 404, ErrorResponse.of("NOT_FOUND", "Book not found"));
                return;
            }
            var req = JsonSupport.readBody(ex, BookService.UpdateStatusRequest.class);
            JsonSupport.send(ex, 200, service.updateStatus(id, req));
        } catch (RuntimeException e) {
            JsonSupport.sendError(ex, e);
        }
    }
}
