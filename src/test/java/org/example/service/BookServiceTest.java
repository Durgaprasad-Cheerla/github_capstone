package org.example.service;

import org.example.domain.Book;
import org.example.domain.BookStatus;
import org.example.persistence.BookRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class BookServiceTest {

    @Test
    @DisplayName("SCRUM-240 AC5: addBook validates required fields and persists")
    void addBook_validatesAndPersists() {
        BookRepository repo = mock(BookRepository.class);
        BookService service = new BookService(repo);

        when(repo.create(any(Book.class))).thenAnswer(inv -> {
            Book in = inv.getArgument(0);
            return new Book("1", in.title(), in.author(), in.status());
        });

        Book created = service.addBook("Clean Code", "Robert C. Martin", BookStatus.TO_READ);

        assertEquals("1", created.id());
        assertEquals("Clean Code", created.title());
        assertEquals("Robert C. Martin", created.author());
        assertEquals(BookStatus.TO_READ, created.status());
        verify(repo).create(any(Book.class));
    }

    @Test
    @DisplayName("SCRUM-240 AC5: addBook rejects blank title")
    void addBook_rejectsBlankTitle() {
        BookRepository repo = mock(BookRepository.class);
        BookService service = new BookService(repo);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> service.addBook("   ", "Author", BookStatus.TO_READ));
        assertTrue(ex.fieldErrors().containsKey("title"));
        verifyNoInteractions(repo);
    }

    @Test
    @DisplayName("SCRUM-240 AC5: addBook rejects blank author")
    void addBook_rejectsBlankAuthor() {
        BookRepository repo = mock(BookRepository.class);
        BookService service = new BookService(repo);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> service.addBook("Title", "\t", BookStatus.TO_READ));
        assertTrue(ex.fieldErrors().containsKey("author"));
        verifyNoInteractions(repo);
    }

    @Test
    @DisplayName("SCRUM-240 AC6: changeStatus persists and returns updated book")
    void changeStatus_updates() {
        BookRepository repo = mock(BookRepository.class);
        BookService service = new BookService(repo);

        Book updated = new Book("b1", "T", "A", BookStatus.FINISHED);
        when(repo.updateStatus(eq("b1"), eq(BookStatus.FINISHED))).thenReturn(updated);

        Book out = service.changeStatus("b1", BookStatus.FINISHED);
        assertEquals(BookStatus.FINISHED, out.status());
        verify(repo).updateStatus("b1", BookStatus.FINISHED);
    }

    @Test
    @DisplayName("SCRUM-240 AC2: listBooks returns repository list")
    void listBooks_returnsAll() {
        BookRepository repo = mock(BookRepository.class);
        BookService service = new BookService(repo);

        when(repo.list()).thenReturn(List.of(
                new Book("1", "T1", "A1", BookStatus.TO_READ),
                new Book("2", "T2", "A2", BookStatus.READING)
        ));

        List<Book> all = service.listBooks();
        assertEquals(2, all.size());
    }
}
