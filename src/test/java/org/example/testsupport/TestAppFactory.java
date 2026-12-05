package org.example.testsupport;

import com.sun.net.httpserver.HttpServer;
import org.example.config.AppConfig;
import org.example.http.HttpServerBootstrap;
import org.example.persistence.FileBookRepository;
import org.example.persistence.JsonFileStore;
import org.example.service.BookService;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Path;

/** Test-only helper to start the app on an ephemeral port with an isolated data directory. */
public final class TestAppFactory {

    private TestAppFactory() {
    }

    public static RunningApp start(Path dataDir) throws IOException {
        AppConfig config = new AppConfig(0, dataDir);
        FileBookRepository repo = new FileBookRepository(new JsonFileStore(config.dataFile()));
        repo.verifyStartup();
        HttpServer server = HttpServerBootstrap.start(config, new BookService(repo));
        int port = ((InetSocketAddress) server.getAddress()).getPort();
        return new RunningApp(server, port, dataDir);
    }

    public record RunningApp(HttpServer server, int port, Path dataDir) {
        public String baseUrl() {
            return "http://" + AppConfig.HOST + ":" + port;
        }

        public void stop() {
            server.stop(0);
        }
    }
}
