package com.library.web;

import com.library.model.StudentAccount;
import com.library.service.StudentAccountService;
import com.library.service.StudentLibraryService;
import com.library.service.StudentPasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/student")
public class StudentController {
    static final String STUDENT_ID = "libraryStudentId";
    static final String STUDENT_NAME = "libraryStudentName";
    private final StudentAccountService accounts;
    private final StudentLibraryService library;
    private final StudentPasswordResetService passwordResets;
    private final SecurityContextRepository securityContextRepository;

    public StudentController(StudentAccountService accounts, StudentLibraryService library,
                             StudentPasswordResetService passwordResets,
                             SecurityContextRepository securityContextRepository) {
        this.accounts = accounts;
        this.library = library;
        this.passwordResets = passwordResets;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody StudentRequests.Registration request) {
        StudentAccount account = accounts.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("status", "registered", "studentId", account.getStudentId()));
    }

    @PostMapping("/login")
    public Map<String, String> login(@Valid @RequestBody StudentRequests.Login request,
                                    HttpServletRequest servletRequest, HttpServletResponse response) {
        StudentAccount account = accounts.authenticate(request.studentIdOrEmail(), request.password());
        if (account == null) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Student ID/email or password is not correct.");
        HttpSession session = servletRequest.getSession(true);
        servletRequest.changeSessionId();
        session.setAttribute(STUDENT_ID, account.getStudentId());
        session.setAttribute(STUDENT_NAME, account.getFullName());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(account.getStudentId(), null,
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, servletRequest, response);
        if (request.rememberMe()) {
            session.setMaxInactiveInterval((int) Duration.ofDays(14).toSeconds());
            ResponseCookie cookie = ResponseCookie.from("JSESSIONID", session.getId())
                    .httpOnly(true).secure(servletRequest.isSecure()).sameSite("Lax").path("/")
                    .maxAge(Duration.ofDays(14)).build();
            response.addHeader("Set-Cookie", cookie.toString());
        }
        return Map.of("studentId", account.getStudentId(), "fullName", account.getFullName());
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
        return Map.of("status", "signed out");
    }

    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(@Valid @RequestBody StudentRequests.ForgotPassword request) {
        passwordResets.requestReset(request.email());
        return Map.of("message", "If an account exists for that email, a reset link will be sent.");
    }

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(@Valid @RequestBody StudentRequests.ResetPassword request) {
        accounts.validatePasswordPair(request.newPassword(), request.confirmPassword());
        passwordResets.resetPassword(request.token(), request.newPassword(), request.confirmPassword());
        return Map.of("status", "password reset");
    }

    @GetMapping("/profile")
    public StudentRequests.Profile profile() { return accounts.profile(studentId()); }

    @PutMapping("/profile")
    public StudentRequests.Profile updateProfile(@Valid @RequestBody StudentRequests.ProfileUpdate request) {
        return accounts.updateProfile(studentId(), request);
    }

    @PutMapping("/change-password")
    public Map<String, String> changePassword(@Valid @RequestBody StudentRequests.ChangePassword request) {
        accounts.changePassword(studentId(), request);
        return Map.of("status", "password changed");
    }

    @GetMapping("/books")
    public Object books(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String category) {
        return library.searchBooks(q, category);
    }

    @GetMapping("/books/search")
    public Object searchBooks(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String category) {
        return library.searchBooks(q, category);
    }

    @GetMapping("/book-categories")
    public List<String> categories() { return library.categories(); }

    @GetMapping("/my-issued-books")
    public Object issuedBooks() throws Exception { return library.issuedBooks(studentId()); }

    @GetMapping("/my-returned-books")
    public Object returnedBooks() throws Exception { return library.returnedBooks(studentId()); }

    @GetMapping("/my-fines")
    public Object fines() throws Exception { return library.fines(studentId()); }

    @GetMapping("/dashboard")
    public Object dashboard() throws Exception { return library.dashboard(studentId()); }

    private String studentId() {
        Object id = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (!(id instanceof String value) || value.isBlank()) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return value;
    }
}
