package com.scholarmate;

import com.scholarmate.entity.EducationLevel;
import com.scholarmate.entity.Gender;
import com.scholarmate.entity.RuleOperator;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipRule;
import com.scholarmate.entity.SocialCategory;
import com.scholarmate.repository.ScholarshipRepository;
import com.scholarmate.validation.IndianStates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.isOneOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The seeded scholarships and the public scholarship API, on the real migrations. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class ScholarshipIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ScholarshipRepository repository;

    @Test
    @Transactional
    @DisplayName("All 61 seeded scholarships are complete and every rule uses known values")
    void seedDataIsValid() {
        List<Scholarship> all = repository.findAll();
        assertEquals(61, all.size());
        for (Scholarship s : all) {
            assertFalse(s.getRequiredDocuments().isEmpty(), s.getSlug() + " has no documents");
            assertTrue(s.getSourceUrl().startsWith("https://"), s.getSlug() + " source");
            assertTrue(s.getApplyUrl().startsWith("https://"), s.getSlug() + " apply link");
            for (ScholarshipRule r : s.getRules()) {
                String where = s.getSlug() + " rule " + r.getLabel();
                assertFalse(r.getValues().isEmpty(), where);
                for (String v : r.getValues()) {
                    switch (r.getField()) {
                        case EDUCATION_LEVEL -> EducationLevel.valueOf(v);
                        case CATEGORY -> SocialCategory.valueOf(v);
                        case GENDER -> Gender.valueOf(v);
                        case DOMICILE_STATE -> assertTrue(IndianStates.ALL.contains(v), where);
                        case HAS_DISABILITY, MINORITY, IS_BPL -> assertTrue(v.equals("true") || v.equals("false"), where);
                        case YEAR_OF_STUDY, CGPA, CLASS10_PERCENTAGE, CLASS12_PERCENTAGE, ANNUAL_FAMILY_INCOME -> {
                            assertTrue(r.getOperator() == RuleOperator.GTE || r.getOperator() == RuleOperator.LTE, where);
                            new java.math.BigDecimal(v);
                        }
                        default -> fail("No check for " + r.getField());
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("Guests can browse scholarships without logging in")
    void publicList() throws Exception {
        mvc.perform(get("/api/scholarships"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(61)))
                .andExpect(jsonPath("$[0].status").value(isOneOf("OPEN", "UPCOMING", "NOT_ANNOUNCED", "CLOSED")));
    }

    @Test
    @DisplayName("Filters: Madhya Pradesh state scholarships appear only for that state")
    void stateFilter() throws Exception {
        mvc.perform(get("/api/scholarships").param("state", "Madhya Pradesh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].slug", hasItem("mp-mmvy")));
        mvc.perform(get("/api/scholarships").param("state", "Kerala"))
                .andExpect(jsonPath("$[*].states", everyItem(hasSize(0))));
    }

    @Test
    @DisplayName("Filters: girls-only and level")
    void levelAndText() throws Exception {
        mvc.perform(get("/api/scholarships").param("q", "pragati").param("level", "DIPLOMA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].slug").value("aicte-pragati-diploma"));
    }

    @Test
    @DisplayName("Details by slug include rules, documents and the official source")
    void details() throws Exception {
        mvc.perform(get("/api/scholarships/aicte-pragati-degree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.title").value("AICTE Pragati Scholarship for Girl Students (Technical Degree)"))
                .andExpect(jsonPath("$.rules[0].field").value("GENDER"))
                .andExpect(jsonPath("$.rules[0].values[0]").value("FEMALE"))
                .andExpect(jsonPath("$.requiredDocuments", hasItem("Admission proof")))
                .andExpect(jsonPath("$.sourceUrl").value(org.hamcrest.Matchers.startsWith("https://scholarships.gov.in/")));
    }

    @Test
    @DisplayName("Unknown slug is 404; an unknown filter value is 400")
    void errors() throws Exception {
        mvc.perform(get("/api/scholarships/no-such-scholarship")).andExpect(status().isNotFound());
        mvc.perform(get("/api/scholarships").param("level", "KINDERGARTEN")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/scholarships").param("sort", "RANDOM")).andExpect(status().isBadRequest());
    }
}
