package com.library.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class StudentRequests {
    private StudentRequests() { }

    public record Registration(
            @NotBlank @Size(max = 30) String studentId,
            @NotBlank @Size(max = 140) String fullName,
            @NotBlank @Email @Size(max = 180) String email,
            @NotBlank @Pattern(regexp = "^\\+?[0-9][0-9\\s().-]{6,19}$", message = "Enter a valid phone number.") String phone,
            @NotBlank @Size(max = 120) String department,
            @NotBlank @Size(max = 30) String yearOfStudy,
            @Size(max = 30) String gender,
            @NotBlank @Size(max = 255) String address,
            @NotBlank @Size(min = 10, max = 72) String password,
            @NotBlank @Size(min = 10, max = 72) String confirmPassword) { }

    public record Login(@NotBlank @Size(max = 180) String studentIdOrEmail,
                        @NotBlank @Size(max = 72) String password,
                        boolean rememberMe) { }

    public record ProfileUpdate(@NotBlank @Size(max = 140) String fullName,
                                @NotBlank @Pattern(regexp = "^\\+?[0-9][0-9\\s().-]{6,19}$", message = "Enter a valid phone number.") String phone,
                                @NotBlank @Size(max = 255) String address) { }

    public record ChangePassword(@NotBlank @Size(max = 72) String currentPassword,
                                 @NotBlank @Size(min = 10, max = 72) String newPassword,
                                 @NotBlank @Size(min = 10, max = 72) String confirmPassword) { }

    public record ForgotPassword(@NotBlank @Email @Size(max = 180) String email) { }

    public record ResetPassword(@NotBlank String token,
                                @NotBlank @Size(min = 10, max = 72) String newPassword,
                                @NotBlank @Size(min = 10, max = 72) String confirmPassword) { }

    public record Profile(String studentId, String fullName, String email, String phone, String department,
                          String yearOfStudy, String gender, String address, String accountStatus) { }
}
