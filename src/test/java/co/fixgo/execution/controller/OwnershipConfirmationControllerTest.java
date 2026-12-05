package co.fixgo.execution.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import co.fixgo.execution.dto.OwnershipConfirmationRequestDto;
import co.fixgo.execution.dto.OwnershipConfirmationResponseDto;
import co.fixgo.execution.service.OwnershipConfirmationService;

@WebMvcTest(OwnershipConfirmationController.class)
class OwnershipConfirmationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OwnershipConfirmationService confirmationService;

    @Test
    void findAllReturnsOkList() throws Exception {
        OwnershipConfirmationResponseDto response = new OwnershipConfirmationResponseDto(
                1L, 10L, 20L, "Verificada", LocalDateTime.of(2026, 12, 5, 14, 0));
        when(confirmationService.findAll()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/ownership-confirmations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].requestId").value(10))
                .andExpect(jsonPath("$[0].professionalId").value(20));
    }

    @Test
    void findByRequestIdReturnsNotFoundWhenMissing() throws Exception {
        when(confirmationService.findByRequestId(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontrada"));

        mockMvc.perform(get("/api/ownership-confirmations/request/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void existsByRequestIdReturnsBooleanPayload() throws Exception {
        when(confirmationService.existsByRequestId(10L)).thenReturn(true);

        mockMvc.perform(get("/api/ownership-confirmations/request/10/exists"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exists").value(true));
    }

    @Test
    void saveReturnsCreatedWhenValid() throws Exception {
        OwnershipConfirmationResponseDto response = new OwnershipConfirmationResponseDto(
                1L, 10L, 20L, "OK", LocalDateTime.of(2026, 12, 5, 14, 0));
        when(confirmationService.save(any(OwnershipConfirmationRequestDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/ownership-confirmations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"requestId":10,"professionalId":20,"notes":"OK"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.requestId").value(10));
    }

    @Test
    void saveReturnsConflictWhenDuplicate() throws Exception {
        when(confirmationService.save(any(OwnershipConfirmationRequestDto.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Duplicada"));

        mockMvc.perform(post("/api/ownership-confirmations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"requestId":10,"professionalId":20,"notes":"Duplicada"}
                        """))
                .andExpect(status().isConflict());
    }
}
