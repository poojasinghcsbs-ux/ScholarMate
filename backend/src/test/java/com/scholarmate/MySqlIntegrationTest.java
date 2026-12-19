package com.scholarmate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static com.scholarmate.StudentProfileIntegrationTest.fromAddressOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The same app against a real MySQL 8.4 (the version used in production) in Docker, instead of
 * H2. It checks what H2 can't: that every Flyway migration runs on MySQL, that Hibernate's
 * validation agrees with MySQL's column types, and MySQL's own constraints and character set.
 * Skipped when Docker isn't running; CI always runs it.
 */
@SpringBootTest(properties = {
        "app.jwt.secret=bXlzcWwtaW50ZWdyYXRpb24tdGVzdC1rZXktbm90LWZvci1wcm9kdWN0aW9uLTAx",
        "app.reminders.enabled=false",
        "app.documents.dir=${java.io.tmpdir}/scholarmate-mysql-test-documents"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class MySqlIntegrationTest {

    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("Every migration runs on MySQL and the 61 verified scholarships are there")
    void migrationsRunOnMySql() throws Exception {
        assertThat(jdbc.queryForObject("SELECT VERSION()", String.class)).startsWith("8.4");
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = TRUE AND version IS NOT NULL",
                Integer.class)).isEqualTo(5);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM scholarships", Integer.class)).isEqualTo(61);
        // Rupee signs and other non-ASCII text in the seed data survive the round trip.
        mvc.perform(get("/api/scholarships/pm-usp-csss"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.amountText").value(org.hamcrest.Matchers.containsString("₹")));
    }

    @Test
    @DisplayName("A student signs up, fills the profile, gets matches, tracks one and is awarded it")
    void studentFlow() throws Exception {
        String token = signUp("mysql.flow@example.test", "प्रिया Test");

        mvc.perform(put("/api/students/me/profile").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", "प्रिया Test", "gender", "FEMALE",
                                "category", "OBC", "domicileState", "Kerala", "educationLevel", "UNDERGRADUATE",
                                "class12Percentage", 92.5, "annualFamilyIncome", 240000))))
                .andExpect(status().isOk())
                // utf8mb4: names in Indian scripts come back unchanged.
                .andExpect(jsonPath("$.fullName").value("प्रिया Test"));

        mvc.perform(get("/api/students/me/recommendations").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").isNotEmpty());

        long scholarshipId = read(mvc.perform(get("/api/scholarships/pm-usp-csss"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("summary").get("id").asLong();
        long applicationId = read(mvc.perform(post("/api/students/me/applications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("scholarshipId", scholarshipId))))
                .andExpect(status().isCreated())
                // The document checklist is stored as JSON.
                .andExpect(jsonPath("$.checklist").isNotEmpty())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(put("/api/students/me/applications/" + applicationId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("status", "AWARDED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.history.length()").value(2));

        mvc.perform(get("/api/students/me/renewals").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("DUE"));
    }

    @Test
    @DisplayName("MySQL enforces one notification per key and only known notification types")
    void notificationConstraints() throws Exception {
        signUp("mysql.notify@example.test", "Notify Test");
        Long userId = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class,
                "mysql.notify@example.test");
        String insert = "INSERT INTO notifications (user_id, type, dedupe_key, title, body, link, created_at) "
                + "VALUES (?, ?, ?, 'Title', 'Body', '/applications', NOW())";

        jdbc.update(insert, userId, "DEADLINE", "deadline:1:30");
        assertThatThrownBy(() -> jdbc.update(insert, userId, "DEADLINE", "deadline:1:30"))
                .isInstanceOf(DataIntegrityViolationException.class);
        // A CHECK failure (MySQL error 3819) reaches Spring as a general SQL error.
        assertThatThrownBy(() -> jdbc.update(insert, userId, "SOMETHING_ELSE", "other:1"))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("ck_notifications_type");
    }

    private String signUp(String email, String name) throws Exception {
        mvc.perform(post("/api/auth/signup").with(fromAddressOf(email)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", name, "email", email,
                                "password", "Secret123"))))
                .andExpect(status().isCreated());
        return read(mvc.perform(post("/api/auth/login").with(fromAddressOf(email))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", "Secret123"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("token").asText();
    }

    private JsonNode read(String body) throws Exception {
        return json.readTree(body);
    }
}
