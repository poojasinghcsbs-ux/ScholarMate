package com.scholarmate;

import com.fasterxml.jackson.databind.JsonNode;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The whole sign-up and login flow through the real security filters and an in-memory
 * database. Each test uses its own email address, so the order of tests does not matter.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class AuthFlowIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    @DisplayName("Sign up, log in, and read the current user with the token")
    void signupLoginAndMe() throws Exception {
        signup("Riya Sharma", "riya@example.com", "Secret123")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.password").doesNotExist());

        String token = loginToken("RIYA@example.com", "Secret123");

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("riya@example.com"))
                .andExpect(jsonPath("$.fullName").value("Riya Sharma"));
    }

    @Test
    @DisplayName("Protected endpoints need a valid token")
    void protectedEndpointsNeedToken() throws Exception {
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Please log in to continue."));

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("A second account with the same email is refused")
    void duplicateEmail() throws Exception {
        signup("Asha Verma", "asha@example.com", "Secret123").andExpect(status().isCreated());
        signup("Asha Again", "Asha@Example.com", "Other456")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An account with this email already exists. Try logging in."));
    }

    @Test
    @DisplayName("The lock after five wrong passwords is saved, so the right password is refused too")
    void lockoutIsPersisted() throws Exception {
        signup("Kabir Rao", "kabir@example.com", "Secret123").andExpect(status().isCreated());

        for (int i = 0; i < 4; i++) {
            login("kabir@example.com", "Wrong999").andExpect(status().isUnauthorized());
        }
        login("kabir@example.com", "Wrong999")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, "900"));
        login("kabir@example.com", "Secret123").andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("Students cannot use admin-only endpoints")
    void studentsAreNotAdmins() throws Exception {
        signup("Meera Iyer", "meera@example.com", "Secret123").andExpect(status().isCreated());
        String token = loginToken("meera@example.com", "Secret123");

        mvc.perform(patch("/api/applications/1/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("The Next.js dev server may call the API from the browser")
    void corsAllowsFrontend() throws Exception {
        mvc.perform(options("/api/auth/login")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));

        mvc.perform(options("/api/auth/login")
                        .header(HttpHeaders.ORIGIN, "https://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }

    private ResultActions signup(String name, String email, String password) throws Exception {
        String body = json.writeValueAsString(new Credentials(name, email, password));
        return mvc.perform(post("/api/auth/signup").with(StudentProfileIntegrationTest.fromAddressOf(email)).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String email, String password) throws Exception {
        String body = json.writeValueAsString(new Credentials(null, email, password));
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String loginToken(String email, String password) throws Exception {
        String response = login(email, password).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(response);
        return node.get("token").asText();
    }

    private record Credentials(String fullName, String email, String password) {
    }
}
