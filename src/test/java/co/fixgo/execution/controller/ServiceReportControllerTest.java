package co.fixgo.execution.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import co.fixgo.execution.config.SecurityConfig;
import co.fixgo.execution.dto.ServiceReportRequestDto;
import co.fixgo.execution.dto.ServiceReportResponseDto;
import co.fixgo.execution.dto.WarrantyStatusResponseDto;
import co.fixgo.execution.security.ApiSecurityErrorHandler;
import co.fixgo.execution.service.ServiceReportService;

@WebMvcTest(ServiceReportController.class)
@Import({SecurityConfig.class, ApiSecurityErrorHandler.class})
class ServiceReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ServiceReportService reportService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void endpointsRequireJwtToken() throws Exception {
        mockMvc.perform(get("/api/service-reports"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void findAllReturnsOkList() throws Exception {
        LocalDateTime created = LocalDateTime.of(2026, 12, 5, 14, 0);
        ServiceReportResponseDto response = new ServiceReportResponseDto(
                1L, 100L, 50L, 1, "Trabajo hecho", "Tuberia", 80000.0, 30,
                created, created.plusDays(30), true, List.of("reports/100/1.jpg"));
        when(reportService.findAll()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/service-reports").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].requestId").value(100))
                .andExpect(jsonPath("$[0].cycle").value(1))
                .andExpect(jsonPath("$[0].photoReferences[0]").value("reports/100/1.jpg"));
    }

    @Test
    void findByIdReturnsNotFoundWhenMissing() throws Exception {
        when(reportService.findById(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontrado"));

        mockMvc.perform(get("/api/service-reports/999").with(jwt()))
                .andExpect(status().isNotFound());
    }

    @Test
    void findLatestByRequestIdReturnsLatestReport() throws Exception {
        LocalDateTime created = LocalDateTime.of(2026, 12, 5, 14, 0);
        ServiceReportResponseDto response = new ServiceReportResponseDto(
                2L, 100L, 50L, 2, "Ajuste", null, 0.0, 15, created, created.plusDays(15), true);
        when(reportService.findLatestByRequestId(100L)).thenReturn(response);

        mockMvc.perform(get("/api/service-reports/request/100/latest").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cycle").value(2))
                .andExpect(jsonPath("$.warrantyActive").value(true));
    }

    @Test
    void getWarrantyStatusReturnsStatusDto() throws Exception {
        LocalDateTime expires = LocalDateTime.of(2027, 1, 4, 14, 0);
        WarrantyStatusResponseDto statusDto = new WarrantyStatusResponseDto(
                100L, true, 1, 50L, 30, expires, true);
        when(reportService.getWarrantyStatus(100L)).thenReturn(statusDto);

        mockMvc.perform(get("/api/service-reports/request/100/warranty-status").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasReport").value(true))
                .andExpect(jsonPath("$.latestCycle").value(1))
                .andExpect(jsonPath("$.warrantyActive").value(true));
    }

    @Test
    void saveReturnsCreatedWhenValid() throws Exception {
        LocalDateTime created = LocalDateTime.of(2026, 12, 5, 14, 0);
        ServiceReportResponseDto response = new ServiceReportResponseDto(
                1L, 100L, 50L, 1, "Cambio de llave", "Llave", 60000.0, 30,
                created, created.plusDays(30), true, List.of("reports/100/foto.jpg"));
        when(reportService.save(any(ServiceReportRequestDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/service-reports")
                .with(jwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"requestId":100,"professionalId":50,"workDone":"Cambio de llave","materials":"Llave","finalValue":60000.0,"warrantyDays":30,"photoReferences":["reports/100/foto.jpg"]}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.cycle").value(1))
                .andExpect(jsonPath("$.photoReferences[0]").value("reports/100/foto.jpg"));
    }

    @Test
    void saveReturnsBadRequestWhenInvalidPayload() throws Exception {
        when(reportService.save(any(ServiceReportRequestDto.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "workDone es obligatorio"));

        mockMvc.perform(post("/api/service-reports")
                .with(jwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"requestId":100,"professionalId":50,"workDone":"","finalValue":1000.0,"warrantyDays":10}
                        """))
                .andExpect(status().isBadRequest());
    }
}
