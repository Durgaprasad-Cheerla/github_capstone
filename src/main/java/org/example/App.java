package org.example;

import com.sun.net.httpserver.HttpServer;
import org.example.config.AppConfig;
import org.example.http.HttpServerBootstrap;
import org.example.persistence.FileBookRepository;
import org.example.persistence.JsonFileStore;
import org.example.service.BookService;

/** Entry point for the Personal Reading Shelf Manager. */
public class App {

    /**
     * Starts the server. Exits with status 1 and a clear message on startup failure.
     *
     * @param args unused
     */
    public static void main(String[] args) {
        AppConfig config;
        try {
            config = AppConfig.fromSystemProperties();
        } catch (IllegalArgumentException e) {
            fail("Startup failed: " + e.getMessage());
            return;
        }
        FileBookRepository repo = new FileBookRepository(new JsonFileStore(config.dataFile()));
        try {
            repo.verifyStartup();
        } catch (RuntimeException e) {
            fail("Startup failed: data store problem at " + config.dataFile().toAbsolutePath()
                    + ": " + e.getMessage());
            return;
        }
        try {
            HttpServer server = HttpServerBootstrap.start(config, new BookService(repo));
            System.out.println("Reading Shelf running at http://" + AppConfig.HOST + ":"
                    + server.getAddress().getPort() + "/");
            System.out.println("Data file: " + config.dataFile().toAbsolutePath());
        } catch (Exception e) {
            fail("Startup failed: cannot bind " + AppConfig.HOST + ":" + config.port()
                    + " (" + e.getMessage() + ")");
        }
    }

    private static void fail(String message) {
        System.err.println(message);
        System.exit(1);
    }
}
