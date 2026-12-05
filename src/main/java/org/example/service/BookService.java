package org.example.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.example.domain.Book;
import org.example.domain.BookStatus;
import org.example.persistence.BookRepository;

/** Application service for book operations. */
public class BookService {

    /**
     * Create-book request.
     *
     * @param title  title
     * @param author author
     * @param status status name
     */
    public record CreateBookRequest(String title, String author, String status) { }

    /**
     * Update-status request.
     *
     * @param status status name
     */
    public record UpdateStatusRequest(String status) { }

    private final BookRepository repository;
    private final Object lock = new Object();

    /**
     * Creates the service.
     *
     * @param repository backing repository
     */
    public BookService(BookRepository repository) {
        this.repository = repository;
    }

    /**
     * Lists all books.
     *
     * @return all books
     */
    public List<Book> list() {
        synchronized (lock) {
            return repository.loadAll();
        }
    }

    /**
     * Validates and creates a book.
     *
     * @param req the request (may be null)
     * @return created book
     * @throws ValidationException if the request is invalid
     */
    public Book create(CreateBookRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        String title = req == null ? null : req.title();
        String author = req == null ? null : req.author();
        if (title == null || title.isBlank()) {
            errors.put("title", "Title is required");
        }
        if (author == null || author.isBlank()) {
            errors.put("author", "Author is required");
        }
        BookStatus status = parseStatus(req == null ? null : req.status(), errors);
        if (!errors.isEmpty()) {
            throw new ValidationException("Validation failed", errors);
        }
        Book book = new Book(UUID.randomUUID(), title.trim(), author.trim(), status);
        synchronized (lock) {
            List<Book> books = new ArrayList<>(repository.loadAll());
            books.add(book);
            repository.saveAll(books);
        }
        return book;
    }

    /**
     * Updates the status of a book.
     *
     * @param id  book id
     * @param req the request (may be null)
     * @return updated book
     * @throws ValidationException if the status is invalid
     * @throws NotFoundException   if no book has the id
     */
    public Book updateStatus(UUID id, UpdateStatusRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        BookStatus status = parseStatus(req == null ? null : req.status(), errors);
        if (!errors.isEmpty()) {
            throw new ValidationException("Validation failed", errors);
        }
        synchronized (lock) {
            List<Book> books = new ArrayList<>(repository.loadAll());
            for (int i = 0; i < books.size(); i++) {
                if (books.get(i).id().equals(id)) {
                    Book updated = books.get(i).withStatus(status);
                    books.set(i, updated);
                    repository.saveAll(books);
                    return updated;
                }
            }
        }
        throw new NotFoundException("Book not found");
    }

    private static BookStatus parseStatus(String value, Map<String, String> errors) {
        if (value == null || value.isBlank()) {
            errors.put("status", "Status is required");
            return null;
        }
        try {
            return BookStatus.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            errors.put("status", "Status must be one of TO_READ, READING, FINISHED");
            return null;
        }
    }
}
