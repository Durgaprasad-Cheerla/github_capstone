package org.example.config;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Application configuration. Host is fixed to loopback.
 *
 * @param port    TCP port to bind
 * @param dataDir directory holding runtime data
 */
public record AppConfig(int port, Path dataDir) {

    /** Loopback host; the server never binds elsewhere. */
    public static final String HOST = "127.0.0.1";

    /**
     * Reads configuration from system properties app.port (default 8080)
     * and app.dataDir (default "data").
     *
     * @return the configuration
     * @throws IllegalArgumentException if the port is invalid
     */
    public static AppConfig fromSystemProperties() {
        String portText = System.getProperty("app.port", "8080");
        int port;
        try {
            port = Integer.parseInt(portText.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid app.port value: " + portText);
        }
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("app.port out of range: " + port);
        }
        return new AppConfig(port, Paths.get(System.getProperty("app.dataDir", "data")));
    }

    /**
     * Returns the path of the books data file.
     *
     * @return dataDir/books.json
     */
    public Path dataFile() {
        return dataDir.resolve("books.json");
    }
}
