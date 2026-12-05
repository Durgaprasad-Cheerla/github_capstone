package org.example.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

/** Serves a fixed allow-list of static assets from the classpath web folder. */
public class StaticFileHandler implements HttpHandler {
    private static final Map<String, String> ROUTES = Map.of(
            "/", "index.html",
            "/index.html", "index.html",
            "/app.js", "app.js",
            "/styles.css", "styles.css");
    private static final Map<String, String> TYPES = Map.of(
            "html", "text/html; charset=utf-8",
            "js", "application/javascript; charset=utf-8",
            "css", "text/css; charset=utf-8");

    /**
     * Serves GET requests for known assets; 404 otherwise.
     *
     * @param ex exchange
     * @throws IOException on I/O failure
     */
    @Override
    public void handle(HttpExchange ex) throws IOException {
        if (!"GET".equals(ex.getRequestMethod())) {
            ex.sendResponseHeaders(405, -1);
            ex.close();
            return;
        }
        String file = ROUTES.get(ex.getRequestURI().getPath());
        if (file == null) {
            JsonSupport.send(ex, 404, ErrorResponse.of("NOT_FOUND", "Not found"));
            return;
        }
        try (InputStream in = StaticFileHandler.class.getResourceAsStream("/web/" + file)) {
            if (in == null) {
                JsonSupport.send(ex, 404, ErrorResponse.of("NOT_FOUND", "Not found"));
                return;
            }
            byte[] bytes = in.readAllBytes();
            ex.getResponseHeaders().set("Content-Type", TYPES.get(file.substring(file.lastIndexOf('.') + 1)));
            ex.getResponseHeaders().set("Cache-Control", "no-cache");
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        }
    }
}
