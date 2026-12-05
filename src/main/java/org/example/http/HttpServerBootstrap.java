package org.example.http;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import org.example.config.AppConfig;
import org.example.service.BookService;

/** Creates and starts the loopback-only HTTP server. */
public final class HttpServerBootstrap {
    private HttpServerBootstrap() { }

    /**
     * Starts the server bound to 127.0.0.1.
     *
     * @param config  app configuration
     * @param service book service
     * @return the started server
     * @throws IOException if binding fails
     */
    public static HttpServer start(AppConfig config, BookService service) throws IOException {
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getByName(AppConfig.HOST), config.port()), 0);
        BooksHandler books = new BooksHandler(service);
        BookStatusHandler status = new BookStatusHandler(service);
        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/books", ex -> {
            String path = ex.getRequestURI().getPath();
            if (path.equals("/api/books") || path.equals("/api/books/")) {
                books.handle(ex);
            } else {
                status.handle(ex);
            }
        });
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        return server;
    }
}
