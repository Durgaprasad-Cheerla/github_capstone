package org.example.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import org.example.service.BookService;

/** Handles GET and POST on /api/books. */
public class BooksHandler implements HttpHandler {
    private final BookService service;

    /**
     * Creates the handler.
     *
     * @param service book service
     */
    public BooksHandler(BookService service) {
        this.service = service;
    }

    /**
     * Handles list and create requests.
     *
     * @param ex exchange
     * @throws IOException on I/O failure
     */
    @Override
    public void handle(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            if ("GET".equals(method)) {
                JsonSupport.send(ex, 200, service.list());
            } else if ("POST".equals(method)) {
                var req = JsonSupport.readBody(ex, BookService.CreateBookRequest.class);
                JsonSupport.send(ex, 201, service.create(req));
            } else {
                ex.getResponseHeaders().set("Allow", "GET, POST");
                JsonSupport.send(ex, 405, ErrorResponse.of("METHOD_NOT_ALLOWED", "Method not allowed"));
            }
        } catch (RuntimeException e) {
            JsonSupport.sendError(ex, e);
        }
    }
}
