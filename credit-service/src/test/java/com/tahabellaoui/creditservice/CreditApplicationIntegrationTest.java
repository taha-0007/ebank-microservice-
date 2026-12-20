package com.tahabellaoui.creditservice;

import com.tahabellaoui.creditservice.entities.CreditApplication;
import com.tahabellaoui.creditservice.entities.CreditChannel;
import com.tahabellaoui.creditservice.entities.CreditStatus;
import com.tahabellaoui.creditservice.entities.TelegramBinding;
import com.tahabellaoui.creditservice.repositories.CreditApplicationRepository;
import com.tahabellaoui.creditservice.repositories.TelegramBindCodeRepository;
import com.tahabellaoui.creditservice.repositories.TelegramBindingRepository;
import com.tahabellaoui.creditservice.services.CreditMcpTools;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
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

    @Autowired
    private TelegramBindCodeRepository bindCodeRepository;

    @Autowired
    private CreditMcpTools creditMcpTools;

    @BeforeEach
    void clearDemoData() {
        applicationRepository.deleteAll();
        bindingRepository.deleteAll();
        bindCodeRepository.deleteAll();
    }

    @Test
    void unauthenticatedRequestIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/credit-applications/my"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clientCanCreateAndReadOwnApplicationButNotAnotherCustomersApplication() throws Exception {
        mockMvc.perform(post("/api/credit-applications")
                        .with(clientJwt("41"))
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
                        .with(clientJwt("41")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(applicationId));

        mockMvc.perform(get("/api/credit-applications/{id}", applicationId)
                        .with(clientJwt("42")))
                .andExpect(status().isForbidden());
    }

    @Test
    void clientCannotAccessAdvisorEndpoints() throws Exception {
        mockMvc.perform(get("/api/advisor/dashboard")
                        .with(clientJwt("41")))
                .andExpect(status().isForbidden());
    }

    @Test
    void clientCanGenerateBindingCodeAndTelegramToolsBindAndSubmitForThatCustomer() throws Exception {
        String response = mockMvc.perform(post("/api/telegram/bind-code")
                        .with(clientJwt("41")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(matchesPattern("\\d{6}")))
                .andExpect(jsonPath("$.expiresAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String code = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(response).get("code").asText();

        creditMcpTools.bindTelegramAccount(code, 7001L);
        String reference = creditMcpTools.submitCreditApplication(
                7001L, new BigDecimal("8000.00"), 18);

        CreditApplication application = applicationRepository.findAll().get(0);
        org.junit.jupiter.api.Assertions.assertEquals(reference, application.getReference());
        org.junit.jupiter.api.Assertions.assertEquals(41L, application.getCustomerId());
        org.junit.jupiter.api.Assertions.assertEquals(CreditChannel.TELEGRAM, application.getChannel());
    }

    @Test
    void advisorCannotGenerateTelegramBindingCode() throws Exception {
        mockMvc.perform(post("/api/telegram/bind-code").with(advisorJwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void advisorCanDecideApplicationsAndAccessDashboard() throws Exception {
        CreditApplication pendingApplication = new CreditApplication();
        pendingApplication.setReference("CR-2026-TEST");
        pendingApplication.setCustomerId(41L);
        pendingApplication.setAmount(new BigDecimal("12500.00"));
        pendingApplication.setDurationMonths(36);
        pendingApplication.setStatus(CreditStatus.PENDING);
        pendingApplication.setChannel(CreditChannel.ANGULAR);
        pendingApplication.setCreatedAt(LocalDateTime.now());
        Long applicationId = applicationRepository.save(pendingApplication).getId();
        mockMvc.perform(post("/api/advisor/applications/{id}/decide", applicationId)
                        .with(advisorJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "ACCEPTED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.decidedBy").value("advisor1"))
                .andExpect(jsonPath("$.decidedAt").isNotEmpty());

        mockMvc.perform(get("/api/advisor/dashboard").with(advisorJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending").value(0))
                .andExpect(jsonPath("$.accepted").value(1))
                .andExpect(jsonPath("$.rejected").value(0))
                .andExpect(jsonPath("$.avgDecisionHours").isNumber());
    }

    @Test
    void advisorDashboardFiltersApplicationsByInclusiveCreationDateRange() throws Exception {
        CreditApplication inRange = new CreditApplication();
        inRange.setReference("CR-2026-RANG");
        inRange.setCustomerId(41L);
        inRange.setAmount(new BigDecimal("1000.00"));
        inRange.setDurationMonths(12);
        inRange.setStatus(CreditStatus.PENDING);
        inRange.setChannel(CreditChannel.ANGULAR);
        inRange.setCreatedAt(LocalDateTime.of(2026, 3, 10, 12, 0));
        applicationRepository.save(inRange);

        CreditApplication outsideRange = new CreditApplication();
        outsideRange.setReference("CR-2026-OUTR");
        outsideRange.setCustomerId(42L);
        outsideRange.setAmount(new BigDecimal("2000.00"));
        outsideRange.setDurationMonths(24);
        outsideRange.setStatus(CreditStatus.ACCEPTED);
        outsideRange.setChannel(CreditChannel.TELEGRAM);
        outsideRange.setCreatedAt(LocalDateTime.of(2026, 3, 11, 12, 0));
        outsideRange.setDecidedAt(LocalDateTime.of(2026, 3, 12, 12, 0));
        applicationRepository.save(outsideRange);

        mockMvc.perform(get("/api/advisor/dashboard")
                        .param("from", LocalDate.of(2026, 3, 10).toString())
                        .param("to", LocalDate.of(2026, 3, 10).toString())
                        .with(advisorJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending").value(1))
                .andExpect(jsonPath("$.accepted").value(0))
                .andExpect(jsonPath("$.rejected").value(0));
    }

    @Test
    void telegramApplicationLookupRequiresBindingAndOnlyReturnsBoundCustomersApplications() {
        assertEquals("Compte Telegram non lié. Utilisez /bind <code> depuis votre espace E-Bank Angular.",
                creditMcpTools.getMyCreditApplications(7001L));

        bindingRepository.save(new TelegramBinding(41L, "7001", LocalDateTime.now()));
        saveApplication("CR-2026-OWN1", 41L, LocalDateTime.of(2026, 3, 10, 12, 0));
        saveApplication("CR-2026-OWN2", 41L, LocalDateTime.of(2026, 3, 11, 12, 0));
        saveApplication("CR-2026-OTHR", 42L, LocalDateTime.of(2026, 3, 12, 12, 0));

        String response = creditMcpTools.getMyCreditApplications(7001L);

        assertTrue(response.contains("CR-2026-OWN1"));
        assertTrue(response.contains("CR-2026-OWN2"));
        assertFalse(response.contains("CR-2026-OTHR"));
    }

    private void saveApplication(String reference, Long customerId, LocalDateTime createdAt) {
        CreditApplication application = new CreditApplication();
        application.setReference(reference);
        application.setCustomerId(customerId);
        application.setAmount(new BigDecimal("12000.00"));
        application.setDurationMonths(24);
        application.setStatus(CreditStatus.PENDING);
        application.setChannel(CreditChannel.TELEGRAM);
        application.setCreatedAt(createdAt);
        applicationRepository.save(application);
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor clientJwt(String customerId) {
        return jwt()
                .jwt(token -> token.claim("customerId", customerId))
                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor advisorJwt() {
        return jwt()
                .jwt(token -> token.claim("preferred_username", "advisor1"))
                .authorities(new SimpleGrantedAuthority("ROLE_ADVISOR"));
    }
}
