package com.library.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import com.library.dao.StudentAccountRepository;
import com.library.model.StudentAccount;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:librarytest;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
@AutoConfigureMockMvc
class WebApplicationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private StudentAccountRepository studentAccounts;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbc;

    @org.junit.jupiter.api.BeforeEach
    void resetStudentTestData() {
        studentAccounts.deleteAll();
        jdbc.execute("CREATE TABLE IF NOT EXISTS issued_books (issue_id BIGINT PRIMARY KEY, student_id VARCHAR(30), book_id BIGINT, issued_on DATE, due_on DATE, status VARCHAR(20), returned_on DATE)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS returned_books (return_id BIGINT PRIMARY KEY, issue_id BIGINT, student_id VARCHAR(30), book_id BIGINT, returned_on DATE, overdue_days INT, fine_amount DECIMAL(10,2))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS fines (fine_id BIGINT PRIMARY KEY, return_id BIGINT, amount DECIMAL(10,2), paid_amount DECIMAL(10,2), status VARCHAR(20), paid_at TIMESTAMP)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS fine_payments (payment_id BIGINT PRIMARY KEY, fine_id BIGINT, amount DECIMAL(10,2), paid_at TIMESTAMP)");
        jdbc.update("DELETE FROM fine_payments");
        jdbc.update("DELETE FROM fines");
        jdbc.update("DELETE FROM returned_books");
        jdbc.update("DELETE FROM issued_books");
        jdbc.update("DELETE FROM books");
    }

    @Test
    void servesTheBrowserApplication() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
            .andExpect(forwardedUrl("index.html"));
        }

        @Test
        void servesTheBrowserJavaScript() throws Exception {
        mockMvc.perform(get("/app.js"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("initialize")));
    }

    @Test
    void protectsLibraryApiWithoutAnAuthenticatedSession() throws Exception {
        mockMvc.perform(get("/api/books"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Please sign in")));
    }

            @Test
            void registersAndAuthenticatesStudentWithBcryptAndOwnProfile() throws Exception {
            String registration = """
                {"studentId":"STU-TEST-1","fullName":"Test Student","email":"student1@example.edu","phone":"+1 555 555 1234","department":"Computer Science","yearOfStudy":"Year 2","gender":"","address":"Test Road","password":"LibraryPass123","confirmPassword":"LibraryPass123"}
                """;
            mockMvc.perform(post("/api/student/register").contentType(APPLICATION_JSON).content(registration))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value("STU-TEST-1"));

            StudentAccount saved = studentAccounts.findById("STU-TEST-1").orElseThrow();
            org.junit.jupiter.api.Assertions.assertTrue(saved.getPasswordHash().startsWith("$2"));
            org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches("LibraryPass123", saved.getPasswordHash()));

            mockMvc.perform(post("/api/student/login").contentType(APPLICATION_JSON)
                    .content("{\"studentIdOrEmail\":\"student1@example.edu\",\"password\":\"wrong-password\",\"rememberMe\":false}"))
                .andExpect(status().isUnauthorized());

            var login = mockMvc.perform(post("/api/student/login").contentType(APPLICATION_JSON)
                    .content("{\"studentIdOrEmail\":\"STU-TEST-1\",\"password\":\"LibraryPass123\",\"rememberMe\":false}"))
                .andExpect(status().isOk()).andReturn();
            MockHttpSession studentSession = (MockHttpSession) login.getRequest().getSession(false);
            mockMvc.perform(get("/student-dashboard.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student-login.html"));
            mockMvc.perform(get("/student-dashboard.html").session(studentSession))
                .andExpect(status().isOk());
            mockMvc.perform(get("/api/student/profile").session(studentSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value("STU-TEST-1"));
            mockMvc.perform(get("/api/dashboard").session(studentSession))
                .andExpect(status().isUnauthorized());

            mockMvc.perform(put("/api/student/profile").session(studentSession).contentType(APPLICATION_JSON)
                    .content("{\"fullName\":\"Updated Student\",\"phone\":\"555-555-3333\",\"address\":\"New Address\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Updated Student"));
            mockMvc.perform(put("/api/student/change-password").session(studentSession).contentType(APPLICATION_JSON)
                    .content("{\"currentPassword\":\"LibraryPass123\",\"newPassword\":\"LibraryPass456\",\"confirmPassword\":\"LibraryPass456\"}"))
                .andExpect(status().isOk());
            mockMvc.perform(post("/api/student/login").contentType(APPLICATION_JSON)
                    .content("{\"studentIdOrEmail\":\"STU-TEST-1\",\"password\":\"LibraryPass456\",\"rememberMe\":true}"))
                .andExpect(status().isOk());
            mockMvc.perform(post("/api/student/logout").session(studentSession).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
            mockMvc.perform(get("/api/student/profile").session(studentSession)).andExpect(status().isUnauthorized());
            }

            @Test
            void studentBookSearchUsesAvailableInventory() throws Exception {
            studentAccounts.save(new StudentAccount("STU-BOOKS", "Book Reader", "books@example.edu",
                "555-555-2222", "History", "Year 1", null, "Campus", passwordEncoder.encode("LibraryPass123")));
            jdbc.update("INSERT INTO books (book_id,isbn,title,author,publisher,category,price,quantity,available_quantity,cover_image_url) VALUES (?,?,?,?,?,?,?,?,?,?)",
                41L, "9781234567890", "Available History", "A. Writer", "Press", "History", 12.50, 2, 1, null);
            var login = mockMvc.perform(post("/api/student/login").contentType(APPLICATION_JSON)
                    .content("{\"studentIdOrEmail\":\"STU-BOOKS\",\"password\":\"LibraryPass123\",\"rememberMe\":false}"))
                .andExpect(status().isOk()).andReturn();
            mockMvc.perform(get("/api/student/books/search?q=History").session((MockHttpSession) login.getRequest().getSession(false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Available History"))
                .andExpect(jsonPath("$[0].availableQuantity").value(1));
            }

            @Test
            void studentTransactionViewsAreScopedToAuthenticatedId() throws Exception {
            StudentAccount self = studentAccounts.save(new StudentAccount("STU-SELF", "Self Reader", "self@example.edu", "555-555-4444", "Art", "Year 2", null, "Campus", passwordEncoder.encode("LibraryPass123")));
            studentAccounts.save(new StudentAccount("STU-OTHER", "Other Reader", "other@example.edu", "555-555-5555", "Art", "Year 2", null, "Campus", passwordEncoder.encode("LibraryPass123")));
            jdbc.update("INSERT INTO books (book_id,isbn,title,author,publisher,category,price,quantity,available_quantity,cover_image_url) VALUES (?,?,?,?,?,?,?,?,?,?)",
                51L, "9781234567891", "Private Loan Book", "B. Writer", "Press", "Art", 15.00, 2, 1, null);
            jdbc.update("INSERT INTO issued_books VALUES (?,?,?,?,?,?,?)", 101L, self.getStudentId(), 51L, java.sql.Date.valueOf("2026-11-01"), java.sql.Date.valueOf("2026-11-10"), "ISSUED", null);
            jdbc.update("INSERT INTO issued_books VALUES (?,?,?,?,?,?,?)", 102L, "STU-OTHER", 51L, java.sql.Date.valueOf("2026-11-02"), java.sql.Date.valueOf("2026-11-12"), "ISSUED", null);
            var login = mockMvc.perform(post("/api/student/login").contentType(APPLICATION_JSON)
                    .content("{\"studentIdOrEmail\":\"STU-SELF\",\"password\":\"LibraryPass123\",\"rememberMe\":false}"))
                .andExpect(status().isOk()).andReturn();
            MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
            mockMvc.perform(get("/api/student/my-issued-books").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$[0].issue_id").value(101));

            jdbc.update("INSERT INTO issued_books VALUES (?,?,?,?,?,?,?)", 103L, self.getStudentId(), 51L, java.sql.Date.valueOf("2026-10-01"), java.sql.Date.valueOf("2026-10-10"), "RETURNED", java.sql.Date.valueOf("2026-10-12"));
            jdbc.update("INSERT INTO returned_books VALUES (?,?,?,?,?,?,?)", 201L, 103L, self.getStudentId(), 51L, java.sql.Date.valueOf("2026-10-12"), 2, 2.00);
            jdbc.update("INSERT INTO fines VALUES (?,?,?,?,?,?)", 301L, 201L, 2.00, 0.00, "PENDING", null);
            mockMvc.perform(get("/api/student/my-returned-books").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(1)));
            mockMvc.perform(get("/api/student/my-fines").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.records[0].pending_amount").value(2.0));
            }

            @Test
            void rejectsDuplicateStudentIdAndEmail() throws Exception {
            String registration = """
                {"studentId":"STU-DUP-1","fullName":"Duplicate Student","email":"duplicate@example.edu","phone":"555-555-1212","department":"Science","yearOfStudy":"Year 1","gender":"","address":"Test Road","password":"LibraryPass123","confirmPassword":"LibraryPass123"}
                """;
            mockMvc.perform(post("/api/student/register").contentType(APPLICATION_JSON).content(registration))
                .andExpect(status().isCreated());
            mockMvc.perform(post("/api/student/register").contentType(APPLICATION_JSON).content(registration))
                .andExpect(status().isConflict());
            String duplicateEmail = registration.replace("STU-DUP-1", "STU-DUP-2");
            mockMvc.perform(post("/api/student/register").contentType(APPLICATION_JSON).content(duplicateEmail))
                .andExpect(status().isConflict());
            }

            @Test
            void linksExistingAdminCreatedStudentOnlyWithMatchingEmail() throws Exception {
            studentAccounts.save(new StudentAccount("STU-LEGACY", "Legacy Student", "legacy@example.edu", "555-555-7777",
                "Math", "Year 3", null, "Campus", null));
            String request = """
                {"studentId":"STU-LEGACY","fullName":"Legacy Student","email":"legacy@example.edu","phone":"555-555-7777","department":"Math","yearOfStudy":"Year 3","gender":"","address":"Campus","password":"LibraryPass123","confirmPassword":"LibraryPass123"}
                """;
            mockMvc.perform(post("/api/student/register").contentType(APPLICATION_JSON).content(request))
                .andExpect(status().isCreated());
            org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches("LibraryPass123",
                studentAccounts.findById("STU-LEGACY").orElseThrow().getPasswordHash()));
            String wrongEmail = request.replace("legacy@example.edu", "intruder@example.edu");
            mockMvc.perform(post("/api/student/register").contentType(APPLICATION_JSON).content(wrongEmail))
                .andExpect(status().isConflict());
            }

            @Test
            void passwordResetTokenIsSingleUse() throws Exception {
            StudentAccount account = studentAccounts.save(new StudentAccount("STU-RESET", "Reset Student", "reset@example.edu",
                "555-555-8888", "Physics", "Year 4", null, "Campus", passwordEncoder.encode("OldLibraryPass123")));
            String token = "one-time-reset-token";
            String tokenHash = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            account.setResetToken(tokenHash, java.time.LocalDateTime.now().plusMinutes(20));
            studentAccounts.save(account);
            String body = "{\"token\":\"" + token + "\",\"newPassword\":\"FreshLibraryPass123\",\"confirmPassword\":\"FreshLibraryPass123\"}";
            mockMvc.perform(post("/api/student/reset-password").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
            org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches("FreshLibraryPass123",
                studentAccounts.findById("STU-RESET").orElseThrow().getPasswordHash()));
            mockMvc.perform(post("/api/student/reset-password").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
            }

            @Test
            void existingAdminSetupStillCreatesAnAdminSession() throws Exception {
            jdbc.execute("CREATE TABLE IF NOT EXISTS admins (admin_id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(80) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            jdbc.execute("CREATE TABLE IF NOT EXISTS settings (setting_key VARCHAR(80) PRIMARY KEY, setting_value VARCHAR(255) NOT NULL, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            jdbc.update("DELETE FROM admins");
            var setup = mockMvc.perform(post("/api/auth/setup").contentType(APPLICATION_JSON)
                    .content("{\"username\":\"preserved-admin\",\"password\":\"AdminLibraryPass123\",\"confirmation\":\"AdminLibraryPass123\"}"))
                .andExpect(status().isOk()).andReturn();
            mockMvc.perform(get("/api/auth/me").session((MockHttpSession) setup.getRequest().getSession(false)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("preserved-admin"));
            }

            @Test
            void refusesStudentProfileWhenAdminRoleIsInSession() throws Exception {
            MockHttpSession session = new MockHttpSession();
            session.setAttribute(WebAuthenticationFilter.ADMIN_ID, 1L);
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(new UsernamePasswordAuthenticationToken("admin", null,
                java.util.List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
            session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
            mockMvc.perform(get("/api/student/profile").session(session))
                .andExpect(status().isForbidden());
            }
}
