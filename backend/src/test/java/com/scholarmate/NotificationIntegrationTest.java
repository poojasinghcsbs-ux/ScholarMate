package com.scholarmate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scholarmate.entity.Role;
import com.scholarmate.entity.User;
import com.scholarmate.notifications.EmailSender;
import com.scholarmate.notifications.ReminderService;
import com.scholarmate.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.scholarmate.StudentProfileIntegrationTest.fromAddressOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Notifications, the daily reminder job, email settings and renewals, on the real migrations. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class NotificationIntegrationTest {

    /** pm-usp-csss closes on 31 Dec 2026 and is renewable. */
    private static final LocalDate PM_USP_DEADLINE = LocalDate.of(2026, 12, 31);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private ReminderService reminders;

    @Autowired
    private UserRepository users;

    @MockitoBean
    private EmailSender email;

    @BeforeEach
    void emailWorks() {
        when(email.isEnabled()).thenReturn(true);
        when(email.send(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
    }

    @Test
    @DisplayName("Deadline reminders go out once per step (30, 7, 1 days), only for applications not yet made")
    void deadlineReminders() throws Exception {
        String token = newStudent("deadline@example.test");
        track(token, "pm-usp-csss");
        long applied = track(token, "aicte-pragati-degree");
        auth(put("/api/students/me/applications/" + applied), token, Map.of("status", "APPLIED")).andExpect(status().isOk());

        // Six days left: the 30-day reminder was missed, so only the 7-day one is sent.
        reminders.runDaily(PM_USP_DEADLINE.minusDays(6));
        reminders.runDaily(PM_USP_DEADLINE.minusDays(6));
        reminders.runDaily(PM_USP_DEADLINE.minusDays(5));
        List<JsonNode> sent = ofType(token, "DEADLINE");
        assertThat(sent).hasSize(1);
        assertThat(sent.get(0).get("title").asText()).startsWith("Last date in 6 days: PM-USP");
        assertThat(sent.get(0).get("link").asText()).isEqualTo("/applications");
        verify(email, times(1)).send(eq("deadline@example.test"), contains("Last date in 6 days"), anyString(), anyString());

        reminders.runDaily(PM_USP_DEADLINE.minusDays(1));
        sent = ofType(token, "DEADLINE");
        assertThat(sent).hasSize(2);
        assertThat(sent.get(0).get("title").asText()).startsWith("Last date tomorrow: PM-USP");

        // After the last date there is nothing more to remind about.
        reminders.runDaily(PM_USP_DEADLINE.plusDays(1));
        assertThat(ofType(token, "DEADLINE")).hasSize(2);
    }

    @Test
    @DisplayName("Unread count, mark one read, mark all read; others' notifications are out of reach")
    void readState() throws Exception {
        String token = newStudent("unread@example.test");
        String other = newStudent("unread.other@example.test");
        track(token, "pm-usp-csss");
        reminders.runDaily(PM_USP_DEADLINE.minusDays(20));
        reminders.runDaily(PM_USP_DEADLINE.minusDays(3));

        auth(get("/api/notifications/unread-count"), token).andExpect(jsonPath("$.unread").value(2));
        long first = ofType(token, "DEADLINE").get(0).get("id").asLong();
        auth(post("/api/notifications/" + first + "/read"), other).andExpect(status().isNotFound());
        auth(post("/api/notifications/" + first + "/read"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));
        auth(get("/api/notifications/unread-count"), token).andExpect(jsonPath("$.unread").value(1));
        auth(post("/api/notifications/read-all"), token).andExpect(status().isNoContent());
        auth(get("/api/notifications/unread-count"), token).andExpect(jsonPath("$.unread").value(0));
        auth(get("/api/notifications/unread-count"), other).andExpect(jsonPath("$.unread").value(0));
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Email settings: all on by default; a type turned off is shown in the app but not emailed")
    void emailSettings() throws Exception {
        String token = newStudent("settings@example.test");
        auth(get("/api/notifications/settings"), token)
                .andExpect(jsonPath("$.emailDeadlineReminders").value(true))
                .andExpect(jsonPath("$.emailNewMatches").value(true))
                .andExpect(jsonPath("$.emailRenewalReminders").value(true))
                .andExpect(jsonPath("$.emailStatusUpdates").value(true))
                .andExpect(jsonPath("$.emailAvailable").value(true));
        auth(put("/api/notifications/settings"), token, Map.of("emailDeadlineReminders", false, "emailNewMatches", true,
                "emailRenewalReminders", true, "emailStatusUpdates", true))
                .andExpect(jsonPath("$.emailDeadlineReminders").value(false));

        track(token, "pm-usp-csss");
        clearInvocations(email);
        reminders.runDaily(PM_USP_DEADLINE.minusDays(4));
        assertThat(ofType(token, "DEADLINE")).hasSize(1);
        verify(email, never()).send(eq("settings@example.test"), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("An email that fails is retried by the next run, and sent only once")
    void emailRetry() throws Exception {
        String token = newStudent("retry@example.test");
        track(token, "pm-usp-csss");
        when(email.send(eq("retry@example.test"), anyString(), anyString(), anyString())).thenReturn(false);
        reminders.runDaily(PM_USP_DEADLINE.minusDays(2));
        when(email.send(eq("retry@example.test"), anyString(), anyString(), anyString())).thenReturn(true);
        reminders.runDaily(PM_USP_DEADLINE.minusDays(2));
        reminders.runDaily(PM_USP_DEADLINE.minusDays(2));
        // One failed attempt, then one success; the third run finds nothing to send.
        verify(email, times(2)).send(eq("retry@example.test"), contains("Last date in 2 days"), anyString(), anyString());
    }

    @Test
    @DisplayName("New matches are announced once, and not for scholarships already tracked")
    void matchAlerts() throws Exception {
        String token = studentWithProfile("matches@example.test");
        JsonNode eligible = json.readTree(auth(get("/api/students/me/recommendations"), token)
                .andReturn().getResponse().getContentAsString()).get("eligible");
        assertThat(eligible.size()).isGreaterThan(1);
        track(token, eligible.get(0).get("slug").asText());

        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        reminders.runDaily(today);
        reminders.runDaily(today);
        reminders.runDaily(today.plusDays(1));
        List<JsonNode> alerts = ofType(token, "NEW_MATCH");
        assertThat(alerts).hasSize(1);
        int expected = eligible.size() - 1;
        assertThat(alerts.get(0).get("title").asText())
                .isEqualTo(expected == 1 ? "A new scholarship matches your profile"
                        : expected + " new scholarships match your profile");
        assertThat(alerts.get(0).get("body").asText()).doesNotContain(eligible.get(0).get("title").asText());
    }

    @Test
    @DisplayName("A status change by the team notifies the student; the student's own changes don't")
    void statusUpdates() throws Exception {
        String token = newStudent("status.note@example.test");
        long id = track(token, "pm-usp-csss");
        auth(put("/api/students/me/applications/" + id), token, Map.of("status", "APPLIED")).andExpect(status().isOk());
        assertThat(ofType(token, "STATUS")).isEmpty();

        String admin = newAdmin("team@example.test");
        auth(patch("/api/applications/" + id + "/status"), admin, Map.of("status", "UNDER_REVIEW"))
                .andExpect(status().isOk());
        List<JsonNode> notes = ofType(token, "STATUS");
        assertThat(notes).hasSize(1);
        assertThat(notes.get(0).get("title").asText()).isEqualTo("Application update: Under review");
    }

    @Test
    @DisplayName("Awarding a renewable scholarship starts renewals; renewing adds next year; reminders follow")
    void renewals() throws Exception {
        String token = newStudent("renew@example.test");
        long id = track(token, "pm-usp-csss");
        auth(put("/api/students/me/applications/" + id), token, Map.of("status", "AWARDED")).andExpect(status().isOk());

        JsonNode list = readJson(auth(get("/api/students/me/renewals"), token));
        assertThat(list).hasSize(1);
        JsonNode first = list.get(0);
        assertThat(first.get("status").asText()).isEqualTo("DUE");
        assertThat(first.get("dueOn").asText()).isEqualTo("2027-12-31");
        assertThat(first.get("academicYear").asText()).matches("\\d{4}-\\d{2}");
        assertThat(first.get("renewalNotes").asText()).contains("NSP");

        // Reminders: a month before, a week before, and once overdue.
        reminders.runDaily(LocalDate.of(2027, 12, 10));
        reminders.runDaily(LocalDate.of(2027, 12, 26));
        reminders.runDaily(LocalDate.of(2028, 1, 5));
        reminders.runDaily(LocalDate.of(2028, 1, 6));
        List<JsonNode> sent = ofType(token, "RENEWAL");
        assertThat(sent).hasSize(3);
        assertThat(sent.get(0).get("title").asText()).startsWith("Renewal overdue:");
        assertThat(sent.get(2).get("title").asText()).startsWith("Renewal due soon:");

        String today = LocalDate.now(ZoneId.of("Asia/Kolkata")).toString();
        long renewalId = first.get("id").asLong();
        auth(post("/api/students/me/renewals/" + renewalId + "/renewed"), token,
                Map.of("renewedOn", LocalDate.parse(today).plusDays(3).toString()))
                .andExpect(status().isBadRequest());
        auth(post("/api/students/me/renewals/" + renewalId + "/renewed"), token, Map.of("renewedOn", today))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RENEWED"))
                .andExpect(jsonPath("$.renewedOn").value(today));
        auth(post("/api/students/me/renewals/" + renewalId + "/renewed"), token, Map.of("renewedOn", today))
                .andExpect(status().isConflict());

        list = readJson(auth(get("/api/students/me/renewals"), token));
        assertThat(list).hasSize(2);
        JsonNode next = list.get(1);
        assertThat(next.get("dueOn").asText()).isEqualTo("2028-12-31");
        assertThat(next.get("status").asText()).isEqualTo("DUE");
        auth(post("/api/students/me/renewals/" + next.get("id").asLong() + "/stop"), token)
                .andExpect(jsonPath("$.status").value("STOPPED"));

        String other = newStudent("renew.other@example.test");
        auth(post("/api/students/me/renewals/" + renewalId + "/stop"), other).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Undoing an award removes renewals not yet done; non-renewable awards have none")
    void undoAward() throws Exception {
        String token = newStudent("undo@example.test");
        long id = track(token, "pm-usp-csss");
        auth(put("/api/students/me/applications/" + id), token, Map.of("status", "AWARDED")).andExpect(status().isOk());
        assertThat(readJson(auth(get("/api/students/me/renewals"), token))).hasSize(1);
        auth(put("/api/students/me/applications/" + id), token, Map.of("status", "APPLIED")).andExpect(status().isOk());
        assertThat(readJson(auth(get("/api/students/me/renewals"), token))).isEmpty();
    }

    @Test
    @DisplayName("Only admins can run the daily job by hand")
    void runByHand() throws Exception {
        String student = newStudent("job.student@example.test");
        auth(post("/api/admin/reminders/run"), student).andExpect(status().isForbidden());
        auth(post("/api/admin/reminders/run"), newAdmin("job.admin@example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deadlineReminders").isNumber());
    }

    // --- helpers ---

    private List<JsonNode> ofType(String token, String type) throws Exception {
        List<JsonNode> found = new ArrayList<>();
        readJson(auth(get("/api/notifications"), token)).forEach(n -> {
            if (n.get("type").asText().equals(type)) {
                found.add(n);
            }
        });
        return found;
    }

    private long track(String token, String slug) throws Exception {
        long scholarshipId = json.readTree(mvc.perform(get("/api/scholarships/" + slug))
                .andReturn().getResponse().getContentAsString()).get("summary").get("id").asLong();
        return readJson(auth(post("/api/students/me/applications"), token, Map.of("scholarshipId", scholarshipId))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private JsonNode readJson(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private ResultActions auth(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private ResultActions auth(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private String newAdmin(String email) throws Exception {
        newStudent(email);
        User user = users.findByEmail(email).orElseThrow();
        user.setRole(Role.ADMIN);
        users.save(user);
        return login(email);
    }

    private String studentWithProfile(String email) throws Exception {
        String token = newStudent(email);
        Map<String, Object> body = new HashMap<>();
        body.put("fullName", "Test Student");
        body.put("gender", "MALE");
        body.put("category", "OBC");
        body.put("domicileState", "Kerala");
        body.put("hasDisability", false);
        body.put("minority", false);
        body.put("educationLevel", "UNDERGRADUATE");
        body.put("course", "B.Tech Computer Science");
        body.put("institution", "College of Engineering Trivandrum");
        body.put("yearOfStudy", 2);
        body.put("cgpa", 8.45);
        body.put("class10Percentage", 92.4);
        body.put("class12Percentage", 88);
        body.put("bpl", false);
        body.put("annualFamilyIncome", 240000);
        auth(put("/api/students/me/profile"), token, body).andExpect(status().isOk());
        return token;
    }

    private String newStudent(String email) throws Exception {
        mvc.perform(post("/api/auth/signup").with(fromAddressOf(email)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", "Test Student", "email", email,
                                "password", "Secret123"))))
                .andExpect(status().isCreated());
        return login(email);
    }

    private String login(String email) throws Exception {
        String response = mvc.perform(post("/api/auth/login").with(fromAddressOf(email)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", "Secret123"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asText();
    }
}
