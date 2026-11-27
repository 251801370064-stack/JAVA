package com.library.dao;

import com.library.model.LibraryBook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LibraryBookRepository extends JpaRepository<LibraryBook, Long> {
    @Query("select b from LibraryBook b where b.availableQuantity > 0 "
            + "and (:query = '' or lower(b.title) like lower(concat('%', :query, '%')) "
            + "or lower(b.author) like lower(concat('%', :query, '%')) "
            + "or lower(b.isbn) like lower(concat('%', :query, '%'))) "
            + "and (:category = '' or lower(b.category) = lower(:category)) order by b.title")
    List<LibraryBook> searchAvailable(@Param("query") String query, @Param("category") String category);

    @Query("select distinct b.category from LibraryBook b where b.availableQuantity > 0 and b.category is not null and b.category <> '' order by b.category")
    List<String> findAvailableCategories();
}
