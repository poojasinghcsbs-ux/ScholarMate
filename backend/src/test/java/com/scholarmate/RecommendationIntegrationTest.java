package com.scholarmate;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.scholarmate.StudentProfileIntegrationTest.fromAddressOf;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Matching through the API on the seeded scholarships. Their dates move from open to closed as
 * time passes, so these checks rely on rules, not on what is open today.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class RecommendationIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    @DisplayName("Details show a signed-in student's match rule by rule, with reasons")
    void detailsMatch() throws Exception {
        String token = studentWithProfile("rahul@example.test");
        mvc.perform(get("/api/scholarships/pm-usp-csss").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.match.status").value("ELIGIBLE"))
                .andExpect(jsonPath("$.summary.match.score").value(100))
                .andExpect(jsonPath("$.summary.match.toConfirm").isNotEmpty())
                .andExpect(jsonPath("$.summary.match.checks[1].yourValue").value("₹2,40,000"));
        mvc.perform(get("/api/scholarships/aicte-pragati-degree").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(jsonPath("$.summary.match.status").value("NOT_ELIGIBLE"))
                .andExpect(jsonPath("$.summary.match.checks[0].outcome").value("NOT_MET"))
                .andExpect(jsonPath("$.summary.match.checks[0].hint").value("Your gender is Male."));
        mvc.perform(get("/api/scholarships/pm-usp-csss"))
                .andExpect(jsonPath("$.summary.match").value(nullValue()));
    }

    @Test
    @DisplayName("The list can keep only scholarships the student qualifies for, and sort by match")
    void eligibleOnlyAndMatchSort() throws Exception {
        String token = studentWithProfile("anita@example.test");
        mvc.perform(get("/api/scholarships?eligibleOnly=true").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].match.status", everyItem(is("ELIGIBLE"))))
                .andExpect(jsonPath("$[*].slug", hasItem("pm-usp-csss")))
                .andExpect(jsonPath("$[*].slug", not(hasItem("aicte-pragati-degree"))));
        mvc.perform(get("/api/scholarships?sort=MATCH").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].match.status").value("ELIGIBLE"))
                .andExpect(jsonPath("$[60].match.status").value("NOT_ELIGIBLE"));
    }

    @Test
    @DisplayName("Guests are asked to log in for matching")
    void guestsMustLogIn() throws Exception {
        mvc.perform(get("/api/scholarships?eligibleOnly=true"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Log in to see the scholarships that match your profile."));
        mvc.perform(get("/api/scholarships?sort=MATCH")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/students/me/recommendations")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Recommendations group scholarships that aren't closed")
    void recommendations() throws Exception {
        String token = studentWithProfile("kiran@example.test");
        mvc.perform(get("/api/students/me/recommendations").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileCompleted").value(13))
                .andExpect(jsonPath("$.profileTotal").value(13))
                .andExpect(jsonPath("$.eligible[*].match.status", everyItem(is("ELIGIBLE"))))
                .andExpect(jsonPath("$.almost[*].match.status", everyItem(is("NOT_ELIGIBLE"))))
                .andExpect(jsonPath("$.maybe").isEmpty())
                .andExpect(jsonPath("$..status", not(hasItem("CLOSED"))));
    }

    @Test
    @DisplayName("With an empty profile nothing is ruled out yet")
    void emptyProfile() throws Exception {
        String token = newStudent("Empty Profile", "empty.profile@example.test");
        mvc.perform(get("/api/students/me/recommendations").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileCompleted").value(0))
                .andExpect(jsonPath("$.almost").isEmpty())
                .andExpect(jsonPath("$.maybe[*].match.status", everyItem(is("MAYBE"))));
    }

    /** An OBC boy from Kerala in his second year of B.Tech, family income ₹2,40,000. */
    private String studentWithProfile(String email) throws Exception {
        String token = newStudent("Test Student", email);
        Map<String, Object> body = new LinkedHashMap<>();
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
        mvc.perform(put("/api/students/me/profile").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isOk());
        return token;
    }

    private String newStudent(String name, String email) throws Exception {
        mvc.perform(post("/api/auth/signup").with(fromAddressOf(email)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", name, "email", email, "password", "Secret123"))))
                .andExpect(status().isCreated());
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", "Secret123"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asText();
    }
}
