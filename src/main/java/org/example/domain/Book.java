package org.example.domain;

import java.util.UUID;

/**
 * A book on the reading shelf. Uniqueness is by id only.
 *
 * @param id     stable identifier
 * @param title  book title
 * @param author book author
 * @param status current reading status
 */
public record Book(UUID id, String title, String author, BookStatus status) {

    /**
     * Returns a copy of this book with a new status.
     *
     * @param newStatus the new status
     * @return updated copy
     */
    public Book withStatus(BookStatus newStatus) {
        return new Book(id, title, author, newStatus);
    }
}
