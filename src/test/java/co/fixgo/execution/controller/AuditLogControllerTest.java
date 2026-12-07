package co.fixgo.execution.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import co.fixgo.execution.config.SecurityConfig;
import co.fixgo.execution.dto.AuditLogResponseDto;
import co.fixgo.execution.security.ApiSecurityErrorHandler;
import co.fixgo.execution.service.AuditLogService;

@WebMvcTest(AuditLogController.class)
@Import({SecurityConfig.class, ApiSecurityErrorHandler.class})
class AuditLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditLogService auditLogService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void findRequiresValidJwtAndReturnsAuditLogsWhenAuthenticated() throws Exception {
        mockMvc.perform(get("/api/audit-logs"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        AuditLogResponseDto dto = new AuditLogResponseDto(
                1L, 50L, "REPORT_REGISTERED", "technical-execution", "SUCCESS",
                LocalDateTime.of(2026, 12, 5, 16, 0), null);
        when(auditLogService.findByModule(null)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/audit-logs")
                .with(jwt().jwt(token -> token.claim("userId", 1L).claim("role", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("REPORT_REGISTERED"))
                .andExpect(jsonPath("$[0].module").value("technical-execution"));
    }
}
