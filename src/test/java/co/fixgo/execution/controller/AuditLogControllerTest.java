package co.fixgo.execution.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import co.fixgo.execution.dto.AuditLogResponseDto;
import co.fixgo.execution.service.AuditLogService;

@WebMvcTest(AuditLogController.class)
class AuditLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditLogService auditLogService;

    @Test
    void findReturnsAuditLogs() throws Exception {
        AuditLogResponseDto dto = new AuditLogResponseDto(
                1L, 50L, "REPORT_REGISTERED", "technical-execution", "SUCCESS",
                LocalDateTime.of(2026, 12, 5, 16, 0), null);
        when(auditLogService.findByModule(null)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/audit-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("REPORT_REGISTERED"))
                .andExpect(jsonPath("$[0].module").value("technical-execution"));
    }
}
