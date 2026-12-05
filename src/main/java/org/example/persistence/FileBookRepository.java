package org.example.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import org.example.domain.Book;

/** Thread-safe file-backed repository. */
public class FileBookRepository implements BookRepository {
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final JsonFileStore store;

    /**
     * Creates the repository.
     *
     * @param store underlying file store
     */
    public FileBookRepository(JsonFileStore store) {
        this.store = store;
    }

    /**
     * Verifies at startup that the data directory and file are usable.
     *
     * @throws PersistenceException if directory or file cannot be created, read, parsed or written
     */
    public void verifyStartup() {
        lock.writeLock().lock();
        try {
            Path dir = store.path().toAbsolutePath().getParent();
            try {
                Files.createDirectories(dir);
            } catch (IOException e) {
                throw new PersistenceException("Cannot create data directory " + dir + ": " + e, e);
            }
            if (!Files.isWritable(dir)) {
                throw new PersistenceException("Data directory is not writable: " + dir, null);
            }
            if (Files.exists(store.path())) {
                if (!Files.isReadable(store.path())) {
                    throw new PersistenceException("Data file is unreadable: " + store.path(), null);
                }
                if (!Files.isWritable(store.path())) {
                    throw new PersistenceException("Data file is not writable: " + store.path(), null);
                }
                try {
                    store.read();
                } catch (IOException e) {
                    throw new PersistenceException("Data file is unreadable or malformed JSON: " + e.getMessage(), e);
                }
            } else {
                try {
                    store.write(new ArrayList<>());
                } catch (IOException e) {
                    throw new PersistenceException("Cannot write data file: " + e, e);
                }
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Loads all books.
     *
     * @return the books
     */
    @Override
    public List<Book> loadAll() {
        lock.readLock().lock();
        try {
            return store.read();
        } catch (IOException e) {
            throw new PersistenceException("Failed to read books: " + e.getMessage(), e);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Saves all books atomically.
     *
     * @param books books to store
     * @return stored books
     */
    @Override
    public List<Book> saveAll(List<Book> books) {
        lock.writeLock().lock();
        try {
            store.write(books);
            return books;
        } catch (IOException e) {
            throw new PersistenceException("Failed to write books: " + e.getMessage(), e);
        } finally {
            lock.writeLock().unlock();
        }
    }
}
