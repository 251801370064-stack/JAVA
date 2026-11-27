package com.library.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "students")
public class StudentAccount {
    @Id
    @Column(name = "student_id", nullable = false, length = 30)
    private String studentId;

    @Column(name = "name", nullable = false, length = 140)
    private String fullName;

    @Column(name = "email", nullable = false, unique = true, length = 180)
    private String email;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "department", length = 120)
    private String department;

    @Column(name = "academic_year", length = 30)
    private String yearOfStudy;

    @Column(name = "gender", length = 30)
    private String gender;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    @Column(name = "role", nullable = false, length = 20)
    private String role = "STUDENT";

    @Column(name = "account_status", nullable = false, length = 20)
    private String accountStatus = "ACTIVE";

    @Column(name = "reset_token_hash", length = 64)
    private String resetTokenHash;

    @Column(name = "reset_token_expires_at")
    private LocalDateTime resetTokenExpiresAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    protected StudentAccount() { }

    public StudentAccount(String studentId, String fullName, String email, String phone, String department,
                          String yearOfStudy, String gender, String address, String passwordHash) {
        this.studentId = studentId;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.department = department;
        this.yearOfStudy = yearOfStudy;
        this.gender = gender;
        this.address = address;
        this.passwordHash = passwordHash;
        this.role = "STUDENT";
        this.accountStatus = "ACTIVE";
    }

    public String getStudentId() { return studentId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getDepartment() { return department; }
    public String getYearOfStudy() { return yearOfStudy; }
    public String getGender() { return gender; }
    public String getAddress() { return address; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }
    public String getAccountStatus() { return accountStatus; }
    public String getResetTokenHash() { return resetTokenHash; }
    public LocalDateTime getResetTokenExpiresAt() { return resetTokenExpiresAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void updateProfile(String fullName, String phone, String address) {
        this.fullName = fullName;
        this.phone = phone;
        this.address = address;
    }

    public void activateAccount(String fullName, String phone, String department, String yearOfStudy,
                                String gender, String address, String passwordHash) {
        this.fullName = fullName;
        this.phone = phone;
        this.department = department;
        this.yearOfStudy = yearOfStudy;
        this.gender = gender;
        this.address = address;
        this.passwordHash = passwordHash;
        this.role = "STUDENT";
        this.accountStatus = "ACTIVE";
    }

    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public void setResetToken(String resetTokenHash, LocalDateTime expiresAt) {
        this.resetTokenHash = resetTokenHash;
        this.resetTokenExpiresAt = expiresAt;
    }
    public void clearResetToken() { setResetToken(null, null); }
}
