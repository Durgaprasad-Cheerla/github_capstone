package org.example.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.example.domain.Book;
import org.example.domain.BookStatus;
import org.example.persistence.BookRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class BookServiceTest {

    @Test
    void create_trimsFields_generatesId_andPersists() {
        BookRepository repo = Mockito.mock(BookRepository.class);
        when(repo.loadAll()).thenReturn(List.of());

        BookService service = new BookService(repo);
        Book created = service.create(new BookService.CreateBookRequest("  Title  ", "  Author ", "TO_READ"));

        assertNotNull(created.id());
        assertEquals("Title", created.title());
        assertEquals("Author", created.author());
        assertEquals(BookStatus.TO_READ, created.status());

        ArgumentCaptor<List<Book>> saved = ArgumentCaptor.forClass(List.class);
        verify(repo).saveAll(saved.capture());
        assertEquals(1, saved.getValue().size());
        assertEquals(created, saved.getValue().get(0));
    }

    @Test
    void create_validatesTitleAuthorAndStatus() {
        BookRepository repo = Mockito.mock(BookRepository.class);
        BookService service = new BookService(repo);

        ValidationException ex = assertThrows(
                ValidationException.class,
                () -> service.create(new BookService.CreateBookRequest(" ", " ", "BAD")));

        assertEquals("Validation failed", ex.getMessage());
        assertEquals(
                Map.of(
                        "title", "Title is required",
                        "author", "Author is required",
                        "status", "Status must be one of TO_READ, READING, FINISHED"),
                ex.getFieldErrors());
    }

    @Test
    void updateStatus_updatesMatchingBook_persists_andReturnsUpdated() {
        BookRepository repo = Mockito.mock(BookRepository.class);
        UUID id = UUID.randomUUID();
        Book original = new Book(id, "T", "A", BookStatus.TO_READ);
        when(repo.loadAll()).thenReturn(new ArrayList<>(List.of(original)));

        BookService service = new BookService(repo);
        Book updated = service.updateStatus(id, new BookService.UpdateStatusRequest("FINISHED"));

        assertEquals(BookStatus.FINISHED, updated.status());

        ArgumentCaptor<List<Book>> saved = ArgumentCaptor.forClass(List.class);
        verify(repo).saveAll(saved.capture());
        assertEquals(1, saved.getValue().size());
        assertEquals(BookStatus.FINISHED, saved.getValue().get(0).status());
    }

    @Test
    void updateStatus_unknownId_throwsNotFound() {
        BookRepository repo = Mockito.mock(BookRepository.class);
        when(repo.loadAll()).thenReturn(List.of());

        BookService service = new BookService(repo);
        NotFoundException ex = assertThrows(
                NotFoundException.class,
                () -> service.updateStatus(UUID.randomUUID(), new BookService.UpdateStatusRequest("READING")));

        assertEquals("Book not found", ex.getMessage());
    }
}
