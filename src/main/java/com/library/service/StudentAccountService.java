package com.library.service;

import com.library.dao.StudentAccountRepository;
import com.library.model.StudentAccount;
import com.library.web.StudentRequests;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class StudentAccountService {
    private final StudentAccountRepository repository;
    private final PasswordEncoder passwordEncoder;

    public StudentAccountService(StudentAccountRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public StudentAccount register(StudentRequests.Registration request) {
        String studentId = required(request.studentId(), "Student ID");
        String email = required(request.email(), "Email").toLowerCase(Locale.ROOT);
        if (!request.password().equals(request.confirmPassword())) throw new IllegalArgumentException("Passwords do not match.");
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) throw new IllegalArgumentException("Password must be at most 72 UTF-8 bytes.");
        StudentAccount existing = repository.findByStudentIdIgnoreCase(studentId).orElse(null);
        if (existing != null) {
            if (existing.getPasswordHash() != null) throw new StudentConflictException("This student ID already has an account.");
            if (!existing.getEmail().equalsIgnoreCase(email)) throw new StudentConflictException("Student ID and email do not match the existing library record.");
            if (!"ACTIVE".equals(existing.getAccountStatus())) throw new IllegalArgumentException("This student account is not active.");
            if (repository.findByEmailIgnoreCase(email).filter(account -> !account.getStudentId().equalsIgnoreCase(studentId)).isPresent()) {
                throw new StudentConflictException("This email address is already registered.");
            }
            existing.activateAccount(required(request.fullName(), "Full name"), required(request.phone(), "Phone"),
                    required(request.department(), "Department"), required(request.yearOfStudy(), "Year of study"),
                    blankToNull(request.gender()), required(request.address(), "Address"), passwordEncoder.encode(request.password()));
            return repository.save(existing);
        }
        if (repository.existsByEmailIgnoreCase(email)) throw new StudentConflictException("This email address is already registered.");
        StudentAccount account = new StudentAccount(studentId, required(request.fullName(), "Full name"), email,
                required(request.phone(), "Phone"), required(request.department(), "Department"),
                required(request.yearOfStudy(), "Year of study"), blankToNull(request.gender()),
                required(request.address(), "Address"), passwordEncoder.encode(request.password()));
        return repository.save(account);
    }

    @Transactional(readOnly = true)
    public StudentAccount authenticate(String identifier, String rawPassword) {
        String value = required(identifier, "Student ID or email");
        StudentAccount account = value.contains("@")
                ? repository.findByEmailIgnoreCase(value).orElse(null)
                : repository.findByStudentIdIgnoreCase(value).orElse(null);
        if (account == null || account.getPasswordHash() == null || !"ACTIVE".equals(account.getAccountStatus())
                || !passwordEncoder.matches(rawPassword, account.getPasswordHash())) return null;
        return account;
    }

    @Transactional(readOnly = true)
    public StudentRequests.Profile profile(String studentId) {
        return toProfile(find(studentId));
    }

    @Transactional
    public StudentRequests.Profile updateProfile(String studentId, StudentRequests.ProfileUpdate request) {
        StudentAccount account = find(studentId);
        account.updateProfile(required(request.fullName(), "Full name"), required(request.phone(), "Phone"),
                required(request.address(), "Address"));
        return toProfile(repository.save(account));
    }

    @Transactional
    public void changePassword(String studentId, StudentRequests.ChangePassword request) {
        StudentAccount account = find(studentId);
        if (!passwordEncoder.matches(request.currentPassword(), account.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        validatePasswordPair(request.newPassword(), request.confirmPassword());
        account.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        repository.save(account);
    }

    public void validatePasswordPair(String password, String confirmation) {
        if (password == null || !password.equals(confirmation)) throw new IllegalArgumentException("Passwords do not match.");
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) throw new IllegalArgumentException("Password must be at most 72 UTF-8 bytes.");
    }

    @Transactional(readOnly = true)
    public StudentAccount find(String studentId) {
        return repository.findByStudentIdIgnoreCase(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student account was not found."));
    }

    StudentRequests.Profile toProfile(StudentAccount account) {
        return new StudentRequests.Profile(account.getStudentId(), account.getFullName(), account.getEmail(), account.getPhone(),
                account.getDepartment(), account.getYearOfStudy(), account.getGender(), account.getAddress(), account.getAccountStatus());
    }

    private String required(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required.");
        return value.trim();
    }

    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
