package com.tahabellaoui.creditservice;

import com.tahabellaoui.creditservice.repositories.CreditApplicationRepository;
import com.tahabellaoui.creditservice.repositories.TelegramBindingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CreditApplicationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CreditApplicationRepository applicationRepository;

    @Autowired
    private TelegramBindingRepository bindingRepository;

    @BeforeEach
    void clearDemoData() {
        applicationRepository.deleteAll();
        bindingRepository.deleteAll();
    }

    @Test
    void customerCanCreateAndReadOwnApplicationButNotAnotherCustomersApplication() throws Exception {
        mockMvc.perform(post("/api/credit-applications")
                        .header("X-Customer-Id", 41)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 12500.00,
                                  "durationMonths": 36
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.channel").value("ANGULAR"))
                .andExpect(jsonPath("$.reference").value(matchesPattern("CR-\\d{4}-[A-F0-9]{4}")));

        Long applicationId = applicationRepository.findAll().get(0).getId();

        mockMvc.perform(get("/api/credit-applications/my")
                        .header("X-Customer-Id", 41))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(applicationId));

        mockMvc.perform(get("/api/credit-applications/{id}", applicationId)
                        .header("X-Customer-Id", 42))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/advisor/applications/{id}/decide", applicationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "ACCEPTED",
                                  "decidedBy": "advisor-7"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.decidedBy").value("advisor-7"))
                .andExpect(jsonPath("$.decidedAt").isNotEmpty());

        mockMvc.perform(get("/api/advisor/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending").value(0))
                .andExpect(jsonPath("$.accepted").value(1))
                .andExpect(jsonPath("$.rejected").value(0))
                .andExpect(jsonPath("$.avgDecisionHours").isNumber());
    }
}
