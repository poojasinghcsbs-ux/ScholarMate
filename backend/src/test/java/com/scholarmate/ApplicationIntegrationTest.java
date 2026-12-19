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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

import static com.scholarmate.StudentProfileIntegrationTest.fromAddressOf;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tracking applications and the document locker, through the API on the real migrations. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class ApplicationIntegrationTest {

    private static final byte[] PDF = "%PDF-1.4\n1 0 obj << >> endobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    @DisplayName("Tracking copies the scholarship's documents and starts the status history")
    void track() throws Exception {
        String token = newStudent("track@example.test");
        long scholarshipId = scholarshipId("pm-usp-csss");
        auth(post("/api/students/me/applications"), token, Map.of("scholarshipId", scholarshipId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLANNED"))
                .andExpect(jsonPath("$.scholarship.slug").value("pm-usp-csss"))
                .andExpect(jsonPath("$.applyUrl").isNotEmpty())
                .andExpect(jsonPath("$.checklist[0].ready").value(false))
                .andExpect(jsonPath("$.history", hasSize(1)))
                .andExpect(jsonPath("$.history[0].from").doesNotExist())
                .andExpect(jsonPath("$.history[0].to").value("PLANNED"))
                .andExpect(jsonPath("$.history[0].by").value("STUDENT"));
        auth(post("/api/students/me/applications"), token, Map.of("scholarshipId", scholarshipId))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Every status change is recorded; dates in the future are refused")
    void updateStatus() throws Exception {
        String token = newStudent("status@example.test");
        long id = track(token, "pm-usp-csss");
        String today = LocalDate.now(ZoneId.of("Asia/Kolkata")).toString();

        Map<String, Object> body = new HashMap<>();
        body.put("status", "APPLIED");
        body.put("appliedOn", today);
        body.put("referenceNumber", "  NSP/2026/123456  ");
        body.put("notes", "Submitted on NSP");
        auth(put("/api/students/me/applications/" + id), token, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andExpect(jsonPath("$.appliedOn").value(today))
                .andExpect(jsonPath("$.referenceNumber").value("NSP/2026/123456"))
                .andExpect(jsonPath("$.history", hasSize(2)))
                .andExpect(jsonPath("$.history[1].from").value("PLANNED"))
                .andExpect(jsonPath("$.history[1].to").value("APPLIED"));

        // Saving again without a status change adds no history row.
        auth(put("/api/students/me/applications/" + id), token, body)
                .andExpect(jsonPath("$.history", hasSize(2)));

        body.put("appliedOn", LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(2).toString());
        auth(put("/api/students/me/applications/" + id), token, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.appliedOn").value("The date you applied can't be in the future."));

        body.put("status", null);
        auth(put("/api/students/me/applications/" + id), token, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.status").exists());
    }

    @Test
    @DisplayName("Students can't see or change another student's applications or documents")
    void ownership() throws Exception {
        String owner = newStudent("owner@example.test");
        String other = newStudent("other@example.test");
        long id = track(owner, "pm-usp-csss");
        long doc = upload(owner, "Income certificate");

        auth(put("/api/students/me/applications/" + id), other, Map.of("status", "APPLIED"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/students/me/applications/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + other))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/students/me/documents/" + doc + "/link").header(HttpHeaders.AUTHORIZATION, "Bearer " + other))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/students/me/documents/" + doc).header(HttpHeaders.AUTHORIZATION, "Bearer " + other))
                .andExpect(status().isNotFound());

        // Nor attach someone else's document to their own checklist.
        long otherApp = track(other, "pm-usp-csss");
        auth(put("/api/students/me/applications/" + otherApp + "/checklist/0"), other,
                Map.of("ready", true, "documentId", doc))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Attaching a document ticks the item; deleting the document unticks it")
    void checklist() throws Exception {
        String token = newStudent("checklist@example.test");
        long id = track(token, "pm-usp-csss");
        long doc = upload(token, "Class 12 marksheet");

        auth(put("/api/students/me/applications/" + id + "/checklist/1"), token, Map.of("ready", true))
                .andExpect(jsonPath("$.checklist[1].ready").value(true));
        auth(put("/api/students/me/applications/" + id + "/checklist/0"), token,
                Map.of("ready", false, "documentId", doc))
                .andExpect(jsonPath("$.checklist[0].ready").value(true))
                .andExpect(jsonPath("$.checklist[0].documentTitle").value("Class 12 marksheet"));
        auth(put("/api/students/me/applications/" + id + "/checklist/99"), token, Map.of("ready", true))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/api/students/me/documents/" + doc).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/students/me/applications").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(jsonPath("$[0].checklist[0].ready").value(false))
                .andExpect(jsonPath("$[0].checklist[0].documentId").doesNotExist())
                .andExpect(jsonPath("$[0].checklist[1].ready").value(true));
    }

    @Test
    @DisplayName("Uploads are checked by their bytes and size, not their name")
    void uploadChecks() throws Exception {
        String token = newStudent("uploads@example.test");
        MockMultipartFile fakePdf = new MockMultipartFile("file", "marks.pdf", "application/pdf",
                "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/students/me/documents").file(fakePdf)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.file").value("Upload a PDF, JPG or PNG file."));

        byte[] big = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(PDF, 0, big, 0, PDF.length);
        mvc.perform(multipart("/api/students/me/documents").file(new MockMultipartFile("file", "big.pdf", "application/pdf", big))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isPayloadTooLarge());

        mvc.perform(multipart("/api/students/me/documents").file(new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest());

        // The type comes from the bytes, so a real PDF named .png is stored as a PDF.
        mvc.perform(multipart("/api/students/me/documents").file(new MockMultipartFile("file", "scan.png", "image/png", PDF))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.title").value("scan"));
    }

    @Test
    @DisplayName("A document opens only through a valid signed link")
    void signedLinks() throws Exception {
        String token = newStudent("links@example.test");
        long doc = upload(token, "Aadhaar card");

        mvc.perform(get("/api/documents/" + doc + "/file?expires=9999999999&signature=forged"))
                .andExpect(status().isForbidden());
        String response = mvc.perform(post("/api/students/me/documents/" + doc + "/link")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String url = json.readTree(response).get("url").asText();

        byte[] body = mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(PDF, body);

        mvc.perform(get(url.replace("/documents/" + doc + "/", "/documents/" + (doc + 1) + "/")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Stop tracking removes the application")
    void deleteApplication() throws Exception {
        String token = newStudent("remove@example.test");
        long id = track(token, "pm-usp-csss");
        mvc.perform(delete("/api/students/me/applications/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/students/me/applications").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private long track(String token, String slug) throws Exception {
        String response = auth(post("/api/students/me/applications"), token, Map.of("scholarshipId", scholarshipId(slug)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }

    private long upload(String token, String title) throws Exception {
        String response = mvc.perform(multipart("/api/students/me/documents")
                        .file(new MockMultipartFile("file", "doc.pdf", "application/pdf", PDF))
                        .param("title", title)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }

    private long scholarshipId(String slug) throws Exception {
        JsonNode detail = json.readTree(mvc.perform(get("/api/scholarships/" + slug))
                .andReturn().getResponse().getContentAsString());
        return detail.get("summary").get("id").asLong();
    }

    private ResultActions auth(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                               String token, Object body) throws Exception {
        return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private String newStudent(String email) throws Exception {
        mvc.perform(post("/api/auth/signup").with(fromAddressOf(email)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", "Test Student", "email", email,
                                "password", "Secret123"))))
                .andExpect(status().isCreated());
        String response = mvc.perform(post("/api/auth/login").with(fromAddressOf(email)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", "Secret123"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asText();
    }
}
