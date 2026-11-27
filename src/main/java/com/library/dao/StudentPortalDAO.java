package com.library.dao;

import com.library.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StudentPortalDAO {
    public Map<String, Object> dashboardStats(String studentId) throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM issued_books WHERE student_id=? AND status='ISSUED') AS current_issues, "
                + "(SELECT COUNT(*) FROM returned_books WHERE student_id=?) AS returned_books, "
                + "(SELECT COUNT(*) FROM issued_books WHERE student_id=? AND status='ISSUED' AND due_on<CURRENT_DATE) AS overdue_books, "
                + "(SELECT COALESCE(SUM(amount-paid_amount),0) FROM fines f JOIN returned_books r ON r.return_id=f.return_id WHERE r.student_id=? AND f.status IN ('PENDING','PARTIAL')) AS pending_fines, "
                + "(SELECT COALESCE(SUM(paid_amount),0) FROM fines f JOIN returned_books r ON r.return_id=f.return_id WHERE r.student_id=?) AS paid_fines";
        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = 1; index <= 5; index++) statement.setString(index, studentId);
            try (ResultSet result = statement.executeQuery()) { result.next(); return row(result); }
        }
    }

    public List<Map<String, Object>> issuedBooks(String studentId) throws SQLException {
        String sql = "SELECT i.issue_id,b.book_id,b.title AS book_title,b.author,i.issued_on,i.due_on,i.status "
                + "FROM issued_books i JOIN books b ON b.book_id=i.book_id WHERE i.student_id=? AND i.status='ISSUED' ORDER BY i.due_on";
        List<Map<String, Object>> rows = query(sql, studentId);
        for (Map<String, Object> row : rows) {
            LocalDate dueDate = LocalDate.parse(String.valueOf(row.get("due_on")));
            long remainingDays = ChronoUnit.DAYS.between(LocalDate.now(), dueDate);
            row.put("remaining_days", remainingDays);
            row.put("overdue_status", remainingDays < 0 ? "OVERDUE" : "ACTIVE");
        }
        return rows;
    }

    public List<Map<String, Object>> returnedBooks(String studentId) throws SQLException {
        String sql = "SELECT r.return_id,i.issue_id,b.title AS book_title,b.author,i.issued_on,r.returned_on,r.fine_amount,r.overdue_days, 'RETURNED' AS return_status "
                + "FROM returned_books r JOIN issued_books i ON i.issue_id=r.issue_id JOIN books b ON b.book_id=r.book_id "
                + "WHERE r.student_id=? ORDER BY r.returned_on DESC";
        return query(sql, studentId);
    }

    public List<Map<String, Object>> fines(String studentId) throws SQLException {
        String sql = "SELECT f.fine_id,i.issue_id,b.title AS book_title,r.returned_on,r.overdue_days,f.amount,f.paid_amount, "
                + "(f.amount-f.paid_amount) AS pending_amount,f.status "
                + "FROM fines f JOIN returned_books r ON r.return_id=f.return_id JOIN issued_books i ON i.issue_id=r.issue_id "
                + "JOIN books b ON b.book_id=r.book_id WHERE r.student_id=? ORDER BY r.returned_on DESC";
        return query(sql, studentId);
    }

    public List<Map<String, Object>> payments(String studentId) throws SQLException {
        String sql = "SELECT p.payment_id,f.fine_id,i.issue_id,b.title AS book_title,p.amount,p.paid_at "
                + "FROM fine_payments p JOIN fines f ON f.fine_id=p.fine_id JOIN returned_books r ON r.return_id=f.return_id "
                + "JOIN issued_books i ON i.issue_id=r.issue_id JOIN books b ON b.book_id=r.book_id "
                + "WHERE r.student_id=? ORDER BY p.paid_at DESC";
        return query(sql, studentId);
    }

    private List<Map<String, Object>> query(String sql, String studentId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                List<Map<String, Object>> rows = new ArrayList<>();
                while (result.next()) rows.add(row(result));
                return rows;
            }
        }
    }

    private Map<String, Object> row(ResultSet result) throws SQLException {
        ResultSetMetaData metadata = result.getMetaData();
        Map<String, Object> values = new LinkedHashMap<>();
        for (int index = 1; index <= metadata.getColumnCount(); index++) {
            String label = metadata.getColumnLabel(index).toLowerCase(Locale.ROOT);
            Object value = result.getObject(index);
            if (value instanceof Date date) value = date.toLocalDate();
            if (value instanceof Timestamp timestamp) value = timestamp.toLocalDateTime();
            if (value instanceof LocalDate || value instanceof LocalDateTime) values.put(label, value.toString());
            else values.put(label, value);
        }
        return values;
    }
}
