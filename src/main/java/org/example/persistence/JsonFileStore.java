package org.example.persistence;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import org.example.domain.Book;

/** Reads and atomically writes the books JSON file using Jackson. */
public class JsonFileStore {
    private final ObjectMapper mapper = new ObjectMapper();
    private final Path path;

    /**
     * Creates the store.
     *
     * @param path data file path
     */
    public JsonFileStore(Path path) {
        this.path = path;
    }

    /**
     * Returns the data file path.
     *
     * @return path
     */
    public Path path() {
        return path;
    }

    /**
     * Reads books; returns an empty list if the file does not exist or is empty.
     *
     * @return books
     * @throws IOException if unreadable or malformed
     */
    public List<Book> read() throws IOException {
        if (!Files.exists(path) || Files.size(path) == 0) {
            return new ArrayList<>();
        }
        List<Book> books = mapper.readValue(path.toFile(), new TypeReference<List<Book>>() { });
        return books == null ? new ArrayList<>() : books;
    }

    /**
     * Writes books atomically (temp file in same directory, then move/replace).
     *
     * @param books books to write
     * @throws IOException on write failure
     */
    public void write(List<Book> books) throws IOException {
        Path dir = path.toAbsolutePath().getParent();
        Files.createDirectories(dir);
        Path tmp = Files.createTempFile(dir, "books", ".tmp");
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), books);
            try {
                Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
