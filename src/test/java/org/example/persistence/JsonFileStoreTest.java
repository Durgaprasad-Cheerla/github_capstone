package org.example.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.example.domain.Book;
import org.example.domain.BookStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonFileStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void readReturnsEmptyListWhenFileMissing() throws Exception {
        Path dataFile = tempDir.resolve("books.json");
        JsonFileStore store = new JsonFileStore(dataFile);

        assertEquals(List.of(), store.read());
    }

    @Test
    void writeThenReadRoundTrips() throws Exception {
        Path dataFile = tempDir.resolve("books.json");
        JsonFileStore store = new JsonFileStore(dataFile);

        List<Book> books = List.of(new Book(UUID.randomUUID(), "Dune", "Frank Herbert", BookStatus.READING));
        store.write(books);

        assertTrue(Files.exists(dataFile));
        assertEquals(books, store.read());
    }
}
