package com.library.dao;

import com.library.model.StudentAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentAccountRepository extends JpaRepository<StudentAccount, String> {
    Optional<StudentAccount> findByEmailIgnoreCase(String email);
    Optional<StudentAccount> findByStudentIdIgnoreCase(String studentId);
    Optional<StudentAccount> findByResetTokenHash(String resetTokenHash);
    boolean existsByEmailIgnoreCase(String email);
}
