package com.scholarmate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scholarmate.admin.RuleCatalog;
import com.scholarmate.entity.Role;
import com.scholarmate.entity.User;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import com.scholarmate.repository.ScholarshipRepository;
import com.scholarmate.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.scholarmate.StudentProfileIntegrationTest.fromAddressOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The admin area through the API, on the real migrations. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class AdminIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private UserRepository users;

    @Autowired
    private ScholarshipRepository scholarships;

    @Autowired
    private ScholarshipApplicationRepository applications;

    @Test
    @DisplayName("Every admin route needs the ADMIN role")
    void adminOnly() throws Exception {
        String student = newStudent("not.admin@example.test");
        for (String path : List.of("/api/admin/analytics", "/api/admin/scholarships", "/api/admin/applications",
                "/api/admin/rule-options", "/api/admin/exports/students.csv")) {
            auth(get(path), student).andExpect(status().isForbidden());
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
        auth(post("/api/admin/scholarships"), student, form("test-x-1")).andExpect(status().isForbidden());
    }

    @Test
    @Transactional(readOnly = true)
    @DisplayName("All 61 seeded scholarships' rules pass the rule editor's checks")
    void seededRulesAreValid() {
        List<String> problems = new ArrayList<>();
        scholarships.findAll().forEach(s -> s.getRules().forEach(r -> {
            String problem = RuleCatalog.check(r.getField(), r.getOperator(), r.getValues());
            if (problem != null) {
                problems.add(s.getSlug() + " " + r.getField() + ": " + problem);
            }
        }));
        assertThat(problems).isEmpty();
        assertThat(scholarships.count()).isGreaterThanOrEqualTo(61);
    }

    @Test
    @DisplayName("A new scholarship is shown to students, with its rules applied")
    void create() throws Exception {
        String admin = newAdmin("create.admin@example.test");
        JsonNode created = readJson(auth(post("/api/admin/scholarships"), admin, form("test-merit-award"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.rules[0].field").value("ANNUAL_FAMILY_INCOME"))
                .andExpect(jsonPath("$.trackedBy").value(0)));

        mvc.perform(get("/api/scholarships/test-merit-award"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.title").value("Test Merit Award"))
                .andExpect(jsonPath("$.rules[0].label").value("Family income up to ₹2,50,000 a year"));
        auth(post("/api/admin/scholarships"), admin, form("test-merit-award"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.slug").value("Another scholarship already uses this web name."));
        auth(get("/api/admin/scholarships/" + created.get("id").asLong()), admin)
                .andExpect(jsonPath("$.requiredDocuments[0]").value("Income certificate"));
    }

    @Test
    @DisplayName("The form reports every problem at once, by field")
    void validation() throws Exception {
        String admin = newAdmin("valid.admin@example.test");
        Map<String, Object> body = form("Bad Slug!");
        body.put("title", " ");
        body.put("applyUrl", "javascript:alert(1)");
        body.put("sourceUrl", "http://insecure.example.gov.in/page");
        body.put("opensOn", "2027-03-01");
        body.put("deadline", "2027-01-01");
        body.put("renewable", false);
        body.put("renewalNotes", "Renew every year");
        body.put("requiredDocuments", List.of("Income certificate", "Income certificate"));
        body.put("rules", List.of(
                rule("CGPA", "IN", List.of("8"), "CGPA 8"),
                rule("CLASS12_PERCENTAGE", "GTE", List.of("120"), "Class 12 above 120"),
                rule("CATEGORY", "IN", List.of("SC", "XYZ"), "SC or XYZ"),
                rule("ANNUAL_FAMILY_INCOME", "LTE", List.of("250000"), "")));
        auth(post("/api/admin/scholarships"), admin, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.slug").exists())
                .andExpect(jsonPath("$.validationErrors.title").exists())
                .andExpect(jsonPath("$.validationErrors.applyUrl").exists())
                .andExpect(jsonPath("$.validationErrors.sourceUrl").exists())
                .andExpect(jsonPath("$.validationErrors.deadline").exists())
                .andExpect(jsonPath("$.validationErrors.renewalNotes").exists())
                .andExpect(jsonPath("$.validationErrors['requiredDocuments[1]']").exists())
                .andExpect(jsonPath("$.validationErrors['rules[0].values']").exists())
                .andExpect(jsonPath("$.validationErrors['rules[1].values']").exists())
                .andExpect(jsonPath("$.validationErrors['rules[2].values']").exists())
                .andExpect(jsonPath("$.validationErrors['rules[3].label']").exists());
    }

    @Test
    @DisplayName("Editing changes what students see; closing hides it and reopening brings it back")
    void editCloseReopen() throws Exception {
        String admin = newAdmin("edit.admin@example.test");
        long id = readJson(auth(post("/api/admin/scholarships"), admin, form("test-edit-award"))
                .andExpect(status().isCreated())).get("id").asLong();

        Map<String, Object> body = form("test-edit-award");
        body.put("title", "Test Edit Award (2027)");
        body.put("rules", List.of(rule("GENDER", "EQ", List.of("FEMALE"), "For girls")));
        auth(put("/api/admin/scholarships/" + id), admin, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rules.length()").value(1));
        mvc.perform(get("/api/scholarships/test-edit-award"))
                .andExpect(jsonPath("$.summary.title").value("Test Edit Award (2027)"))
                .andExpect(jsonPath("$.rules[0].label").value("For girls"));

        auth(post("/api/admin/scholarships/" + id + "/close"), admin).andExpect(jsonPath("$.active").value(false));
        mvc.perform(get("/api/scholarships/test-edit-award")).andExpect(status().isNotFound());
        mvc.perform(get("/api/scholarships").param("q", "Test Edit Award"))
                .andExpect(jsonPath("$[*].slug", not(hasItem("test-edit-award"))));
        auth(get("/api/admin/scholarships"), admin)
                .andExpect(jsonPath("$[?(@.slug == 'test-edit-award')].active").value(false));

        auth(post("/api/admin/scholarships/" + id + "/reopen"), admin).andExpect(jsonPath("$.active").value(true));
        mvc.perform(get("/api/scholarships/test-edit-award")).andExpect(status().isOk());
        auth(put("/api/admin/scholarships/999999"), admin, body).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Analytics count students, applications, the award rate and the amount awarded")
    void analytics() throws Exception {
        String admin = newAdmin("stats.admin@example.test");
        JsonNode before = readJson(auth(get("/api/admin/analytics"), admin).andExpect(status().isOk()));

        String student = newStudent("stats.student@example.test");
        long first = track(student, "pm-usp-csss");
        long second = track(student, "aicte-pragati-degree");
        auth(put("/api/students/me/applications/" + first), student, Map.of("status", "AWARDED")).andExpect(status().isOk());
        auth(put("/api/students/me/applications/" + second), student, Map.of("status", "NOT_SELECTED"))
                .andExpect(status().isOk());

        JsonNode after = readJson(auth(get("/api/admin/analytics"), admin));
        assertThat(after.at("/students/total").asLong()).isEqualTo(before.at("/students/total").asLong() + 1);
        assertThat(after.at("/applications/total").asLong()).isEqualTo(before.at("/applications/total").asLong() + 2);
        // PM-USP is ₹12,000 a year.
        assertThat(after.at("/applications/amountAwardedPerYear").asLong())
                .isEqualTo(before.at("/applications/amountAwardedPerYear").asLong() + 12_000);
        assertThat(after.at("/applications/awardRatePercent").isInt()).isTrue();
        assertThat(after.at("/students/profileCompletion").size()).isEqualTo(4);
        assertThat(after.at("/scholarships/active").asLong()).isGreaterThanOrEqualTo(61);
        assertThat(after.at("/applications/byStatus").toString()).contains("Awarded", "Not selected");
    }

    @Test
    @DisplayName("Exports have no names or emails, and formula-like text is neutralised")
    void exports() throws Exception {
        String admin = newAdmin("export.admin@example.test");
        String student = newStudent("=cmd@example.test", "=HYPERLINK(\"http://evil.example\",\"x\")");
        track(student, "pm-usp-csss");
        Map<String, Object> body = form("test-formula-award");
        body.put("title", "=1+2 Formula Award");
        auth(post("/api/admin/scholarships"), admin, body).andExpect(status().isCreated());

        for (String name : List.of("students", "applications", "scholarships")) {
            String csv = auth(get("/api/admin/exports/" + name + ".csv"), admin)
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                            org.hamcrest.Matchers.startsWith("attachment; filename=\"scholarmate-" + name)))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            assertThat(csv).startsWith("\uFEFF");
            assertThat(csv).doesNotContain("@example.test", "HYPERLINK", "Test Student");
        }
        String csv = auth(get("/api/admin/exports/scholarships.csv"), admin)
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(csv).contains(",'=1+2 Formula Award,").doesNotContain(",=1+2");
        auth(get("/api/admin/exports/passwords.csv"), admin).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("The admin list of applications filters by status, and status changes notify the student")
    void applications() throws Exception {
        String admin = newAdmin("apps.admin@example.test");
        String student = newStudent("apps.student@example.test");
        long id = track(student, "pm-usp-csss");
        auth(get("/api/admin/applications").param("status", "PLANNED"), admin)
                .andExpect(jsonPath("$[?(@.id == " + id + ")].studentName").value("Test Student"));
        auth(post("/api/admin/scholarships"), admin, form("test-unused-check")).andExpect(status().isCreated());
        auth(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/applications/" + id + "/status"),
                admin, Map.of("status", "UNDER_REVIEW")).andExpect(status().isOk());
        auth(get("/api/admin/applications").param("status", "PLANNED"), admin)
                .andExpect(jsonPath("$[*].id", not(hasItem((int) id))));
        auth(get("/api/notifications/unread-count"), student).andExpect(jsonPath("$.unread").value(1));
    }

    /** Removes the scholarships these tests created, so other test classes still see the 61 seeded ones. */
    @AfterEach
    void removeTestScholarships() {
        scholarships.deleteAll(scholarships.findAll().stream()
                .filter(s -> s.getSlug().startsWith("test-") && applications.countByScholarshipId(s.getId()) == 0)
                .toList());
    }

    // --- helpers ---

    static Map<String, Object> form(String slug) {
        Map<String, Object> body = new HashMap<>();
        body.put("slug", slug);
        body.put("title", "Test Merit Award");
        body.put("provider", "Test Foundation");
        body.put("providerType", "PRIVATE");
        body.put("description", "For students from families with a low income.");
        body.put("amountText", "₹10,000 a year");
        body.put("amountValue", 10000);
        body.put("opensOn", "2026-01-01");
        body.put("deadline", "2099-12-31");
        body.put("applyUrl", "https://scholarships.gov.in/");
        body.put("sourceUrl", "https://scholarships.gov.in/public/test.pdf");
        body.put("renewable", true);
        body.put("renewalNotes", "Renew every year with 50% marks.");
        body.put("requiredDocuments", List.of("Income certificate", "Class 12 marksheet"));
        body.put("rules", List.of(rule("ANNUAL_FAMILY_INCOME", "LTE", List.of("250000"),
                "Family income up to ₹2,50,000 a year")));
        return body;
    }

    static Map<String, Object> rule(String field, String operator, List<String> values, String label) {
        return Map.of("field", field, "operator", operator, "values", values, "label", label, "mustMeet", true,
                "weight", 1);
    }

    private long track(String token, String slug) throws Exception {
        long scholarshipId = json.readTree(mvc.perform(get("/api/scholarships/" + slug))
                .andReturn().getResponse().getContentAsString()).get("summary").get("id").asLong();
        return readJson(auth(post("/api/students/me/applications"), token, Map.of("scholarshipId", scholarshipId))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private JsonNode readJson(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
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

    private String newStudent(String email) throws Exception {
        return newStudent(email, "Test Student");
    }

    private String newStudent(String email, String name) throws Exception {
        mvc.perform(post("/api/auth/signup").with(fromAddressOf(email)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", name, "email", email,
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
