package org.example.persistence;

import java.util.List;
import org.example.domain.Book;

/** Storage abstraction for books. */
public interface BookRepository {
    /**
     * Loads all books.
     *
     * @return the books
     */
    List<Book> loadAll();

    /**
     * Replaces all stored books.
     *
     * @param books books to store
     * @return the stored books
     */
    List<Book> saveAll(List<Book> books);

    /** Unchecked wrapper for storage failures. */
    class PersistenceException extends RuntimeException {
        /**
         * Creates the exception.
         *
         * @param message detail
         * @param cause   cause
         */
        public PersistenceException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
