package org.example.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.example.domain.Book;
import org.example.domain.BookStatus;
import org.example.persistence.BookRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookServiceTest {

    @Test
    void listDelegatesToRepository() {
        BookRepository repo = mock(BookRepository.class);
        when(repo.loadAll()).thenReturn(List.of());

        BookService service = new BookService(repo);

        assertEquals(0, service.list().size());
        verify(repo, times(1)).loadAll();
    }

    @Test
    void createTrimsTitleAndAuthorAndPersists() {
        BookRepository repo = mock(BookRepository.class);
        when(repo.loadAll()).thenReturn(new ArrayList<>());
        when(repo.saveAll(org.mockito.ArgumentMatchers.anyList()))
                .thenAnswer(inv -> inv.getArgument(0));

        BookService service = new BookService(repo);

        Book created = service.create(new BookService.CreateBookRequest("  Dune  ", "  Frank Herbert ", "TO_READ"));

        assertNotNull(created.id());
        assertEquals("Dune", created.title());
        assertEquals("Frank Herbert", created.author());
        assertEquals(BookStatus.TO_READ, created.status());

        ArgumentCaptor<List<Book>> saved = ArgumentCaptor.forClass(List.class);
        verify(repo, times(1)).saveAll(saved.capture());
        assertEquals(1, saved.getValue().size());
        assertEquals(created, saved.getValue().get(0));
    }

    @Test
    void createRejectsBlankTitleAndAuthorAndStatus() {
        BookService service = new BookService(mock(BookRepository.class));

        ValidationException ex = assertThrows(ValidationException.class,
                () -> service.create(new BookService.CreateBookRequest(" ", " ", " ")));

        assertEquals("Validation failed", ex.getMessage());
        assertEquals("Title is required", ex.getFieldErrors().get("title"));
        assertEquals("Author is required", ex.getFieldErrors().get("author"));
        assertEquals("Status is required", ex.getFieldErrors().get("status"));
    }

    @Test
    void updateStatusUpdatesBookAndPersists() {
        UUID id = UUID.randomUUID();
        Book existing = new Book(id, "Dune", "Frank Herbert", BookStatus.TO_READ);

        BookRepository repo = mock(BookRepository.class);
        when(repo.loadAll()).thenReturn(new ArrayList<>(List.of(existing)));
        when(repo.saveAll(org.mockito.ArgumentMatchers.anyList()))
                .thenAnswer(inv -> inv.getArgument(0));

        BookService service = new BookService(repo);

        Book updated = service.updateStatus(id, new BookService.UpdateStatusRequest("FINISHED"));

        assertEquals(BookStatus.FINISHED, updated.status());
        verify(repo, times(1)).saveAll(org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void updateStatusForMissingBookThrowsNotFound() {
        BookRepository repo = mock(BookRepository.class);
        when(repo.loadAll()).thenReturn(List.of());

        BookService service = new BookService(repo);

        assertThrows(NotFoundException.class,
                () -> service.updateStatus(UUID.randomUUID(), new BookService.UpdateStatusRequest("READING")));
    }

    @Test
    void updateStatusRejectsInvalidStatus() {
        BookService service = new BookService(mock(BookRepository.class));

        ValidationException ex = assertThrows(ValidationException.class,
                () -> service.updateStatus(UUID.randomUUID(), new BookService.UpdateStatusRequest("NOT_A_STATUS")));

        assertEquals("Status must be one of TO_READ, READING, FINISHED", ex.getFieldErrors().get("status"));
    }
}
