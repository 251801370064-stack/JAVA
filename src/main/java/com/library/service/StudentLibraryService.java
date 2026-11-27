package com.library.service;

import com.library.dao.LibraryBookRepository;
import com.library.dao.StudentPortalDAO;
import com.library.model.LibraryBook;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

@Service
public class StudentLibraryService {
    private final LibraryBookRepository books;
    private final StudentPortalDAO portalDAO;
    private final StudentAccountService accounts;

    public StudentLibraryService(LibraryBookRepository books, StudentPortalDAO portalDAO, StudentAccountService accounts) {
        this.books = books;
        this.portalDAO = portalDAO;
        this.accounts = accounts;
    }

    public List<BookView> searchBooks(String query, String category) {
        String normalizedQuery = query == null ? "" : query.trim();
        String normalizedCategory = category == null ? "" : category.trim();
        return books.searchAvailable(normalizedQuery, normalizedCategory).stream().map(this::toBookView).toList();
    }

    public List<String> categories() { return books.findAvailableCategories(); }
    public List<Map<String, Object>> issuedBooks(String studentId) throws SQLException { return portalDAO.issuedBooks(studentId); }
    public List<Map<String, Object>> returnedBooks(String studentId) throws SQLException { return portalDAO.returnedBooks(studentId); }

    public Map<String, Object> fines(String studentId) throws SQLException {
        return Map.of("records", portalDAO.fines(studentId), "payments", portalDAO.payments(studentId));
    }

    public Map<String, Object> dashboard(String studentId) throws Exception {
        return Map.of("profile", accounts.profile(studentId), "stats", portalDAO.dashboardStats(studentId),
                "recentIssuedBooks", portalDAO.issuedBooks(studentId).stream().limit(5).toList());
    }

    private BookView toBookView(LibraryBook book) {
        return new BookView(book.getId(), book.getIsbn(), book.getTitle(), book.getAuthor(), book.getPublisher(),
                book.getCategory(), book.getPrice(), book.getAvailableQuantity(), book.getCoverImageUrl());
    }

    public record BookView(Long id, String isbn, String title, String author, String publisher,
                           String category, java.math.BigDecimal price, int availableQuantity, String coverImageUrl) { }
}
