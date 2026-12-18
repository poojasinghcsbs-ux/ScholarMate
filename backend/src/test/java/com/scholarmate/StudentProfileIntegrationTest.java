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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The profile API against the real database schema (Flyway migrations on H2). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class StudentProfileIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    @DisplayName("A new account starts with an empty profile")
    void newAccountHasEmptyProfile() throws Exception {
        String token = newStudent("Neha Gupta", "neha@example.com");

        mvc.perform(get("/api/students/me/profile").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Neha Gupta"))
                .andExpect(jsonPath("$.email").value("neha@example.com"))
                .andExpect(jsonPath("$.category").doesNotExist())
                .andExpect(jsonPath("$.completedFields").value(0))
                .andExpect(jsonPath("$.totalFields").value(13));
    }

    @Test
    @DisplayName("Saving the profile stores every field and renames the account")
    void saveFullProfile() throws Exception {
        String token = newStudent("Arjun Nair", "arjun@example.com");
        Map<String, Object> body = fullProfile("Arjun K Nair");

        save(token, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Arjun K Nair"))
                .andExpect(jsonPath("$.category").value("OBC"))
                .andExpect(jsonPath("$.domicileState").value("Kerala"))
                .andExpect(jsonPath("$.educationLevel").value("UNDERGRADUATE"))
                .andExpect(jsonPath("$.cgpa").value(8.45))
                .andExpect(jsonPath("$.annualFamilyIncome").value(240000))
                .andExpect(jsonPath("$.completedFields").value(13));

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(jsonPath("$.fullName").value("Arjun K Nair"));
    }

    @Test
    @DisplayName("Out-of-range values come back as field errors")
    void invalidValues() throws Exception {
        String token = newStudent("Sara Khan", "sara@example.com");
        Map<String, Object> body = fullProfile("Sara Khan");
        body.put("cgpa", 11);
        body.put("class12Percentage", 101);
        body.put("yearOfStudy", 0);
        body.put("domicileState", "Atlantis");
        body.put("annualFamilyIncome", -5);

        save(token, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.cgpa").value("CGPA must be between 0 and 10"))
                .andExpect(jsonPath("$.validationErrors.class12Percentage").value("Percentage must be between 0 and 100"))
                .andExpect(jsonPath("$.validationErrors.yearOfStudy").value("Year of study must be between 1 and 6"))
                .andExpect(jsonPath("$.validationErrors.domicileState")
                        .value("Choose a state or union territory from the list"))
                .andExpect(jsonPath("$.validationErrors.annualFamilyIncome").value("Income cannot be negative"));
    }

    @Test
    @DisplayName("An unknown choice such as category \"VIP\" is a 400, not a 500")
    void unknownEnumValue() throws Exception {
        String token = newStudent("Dev Patel", "dev@example.com");
        Map<String, Object> body = fullProfile("Dev Patel");
        body.put("category", "VIP");

        save(token, body).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Empty fields clear what was saved before")
    void clearingFields() throws Exception {
        String token = newStudent("Isha Roy", "isha@example.com");
        save(token, fullProfile("Isha Roy")).andExpect(status().isOk());

        Map<String, Object> nameOnly = new LinkedHashMap<>();
        nameOnly.put("fullName", "Isha Roy");
        nameOnly.put("course", "  ");
        save(token, nameOnly)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.course").doesNotExist())
                .andExpect(jsonPath("$.completedFields").value(0));
    }

    @Test
    @DisplayName("Routes that took a student id are gone")
    void oldIdRoutesRemoved() throws Exception {
        String token = newStudent("Old Route", "oldroute@example.com");
        mvc.perform(get("/api/students/1/profile").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/students/1/dashboard").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/students/me/dashboard").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(0));
    }

    private Map<String, Object> fullProfile(String name) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", name);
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
        return body;
    }

    private ResultActions save(String token, Map<String, Object> body) throws Exception {
        return mvc.perform(put("/api/students/me/profile")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    /** Each test student signs up from its own address, so the per-network signup limit is not reached. */
    static RequestPostProcessor fromAddressOf(String email) {
        return request -> {
            request.setRemoteAddr("10.0." + Math.floorMod(email.hashCode(), 250) + ".1");
            return request;
        };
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
