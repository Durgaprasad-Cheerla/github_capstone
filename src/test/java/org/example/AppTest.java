package org.example;

import org.example.domain.Book;
import org.example.domain.BookStatus;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class AppTest {
    @Test
    void entryPointClassIsLoadable() {
        assertNotNull(App.class);
    }

    @Test
    void bookWithStatusReturnsUpdatedCopy() {
        Book book = new Book(UUID.randomUUID(), "Dune", "Frank Herbert", BookStatus.values()[0]);
        BookStatus other = BookStatus.values()[BookStatus.values().length - 1];

        Book updated = book.withStatus(other);

        assertEquals(other, updated.status());
        assertEquals(book.id(), updated.id());
        assertEquals(book.title(), updated.title());
    }
}
