package com.tahabellaoui.analyticsservice;

import com.tahabellaoui.analyticsservice.config.SecurityConfig;
import com.tahabellaoui.analyticsservice.config.KafkaStreamsConfig;
import com.tahabellaoui.analyticsservice.controllers.AnalyticsRestController;
import com.tahabellaoui.analyticsservice.services.AnalyticsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.when;

@WebMvcTest(value = AnalyticsRestController.class,
        properties = "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8180/realms/ebank")
@Import({SecurityConfig.class, KafkaStreamsConfig.class})
class AnalyticsSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalyticsService analyticsService;

    @Test
    void statsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/analytics/stats"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clientRoleCannotReadAdvisorAnalytics() throws Exception {
        mockMvc.perform(get("/api/analytics/stats")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void advisorRoleCanReadStats() throws Exception {
        when(analyticsService.getAllStats()).thenReturn(List.of());

        mockMvc.perform(get("/api/analytics/stats")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADVISOR"))))
                .andExpect(status().isOk());
    }
}
