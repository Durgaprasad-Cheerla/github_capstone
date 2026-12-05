package org.example.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;
import org.example.persistence.BookRepository;
import org.example.service.NotFoundException;
import org.example.service.ValidationException;

/** JSON read/write helpers and shared error mapping for handlers. */
public final class JsonSupport {
    /** Shared mapper. */
    public static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonSupport() { }

    /**
     * Writes a JSON response.
     *
     * @param ex     exchange
     * @param status HTTP status
     * @param body   object to serialise
     * @throws IOException on write failure
     */
    public static void send(HttpExchange ex, int status, Object body) throws IOException {
        byte[] bytes = MAPPER.writeValueAsBytes(body);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    /**
     * Parses the request body as JSON.
     *
     * @param ex   exchange
     * @param type target type
     * @param <T>  target type
     * @return parsed object
     * @throws ValidationException if the body is missing or malformed
     */
    public static <T> T readBody(HttpExchange ex, Class<T> type) {
        try {
            return MAPPER.readValue(ex.getRequestBody(), type);
        } catch (IOException e) {
            throw new ValidationException("Malformed or missing JSON body", Map.of());
        }
    }

    /**
     * Maps an exception to an error response and sends it.
     *
     * @param ex exchange
     * @param t  the failure
     * @throws IOException on write failure
     */
    public static void sendError(HttpExchange ex, Throwable t) throws IOException {
        if (t instanceof ValidationException v) {
            send(ex, 400, new ErrorResponse("VALIDATION", v.getMessage(), v.getFieldErrors()));
        } else if (t instanceof NotFoundException n) {
            send(ex, 404, ErrorResponse.of("NOT_FOUND", n.getMessage()));
        } else if (t instanceof BookRepository.PersistenceException p) {
            send(ex, 500, ErrorResponse.of("PERSISTENCE", p.getMessage()));
        } else {
            send(ex, 500, ErrorResponse.of("INTERNAL", "Unexpected server error"));
        }
    }
}
