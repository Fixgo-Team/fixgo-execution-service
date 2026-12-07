package co.fixgo.execution.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import co.fixgo.execution.dto.OwnershipConfirmationRequestDto;
import co.fixgo.execution.dto.OwnershipConfirmationResponseDto;
import co.fixgo.execution.mapper.OwnershipConfirmationMapper;
import co.fixgo.execution.model.OwnershipConfirmation;
import co.fixgo.execution.repository.OwnershipConfirmationRepository;
import co.fixgo.execution.security.ActorRole;
import co.fixgo.execution.security.CurrentActor;
import co.fixgo.execution.security.CurrentActorProvider;
import co.fixgo.execution.service.AuditLogService;

@ExtendWith(MockitoExtension.class)
class OwnershipConfirmationServiceImplTest {

    @Mock
    private OwnershipConfirmationRepository confirmationRepository;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private CurrentActorProvider currentActorProvider;

    private OwnershipConfirmationMapper confirmationMapper;
    private OwnershipConfirmationServiceImpl service;

    @BeforeEach
    void setUp() {
        confirmationMapper = new OwnershipConfirmationMapper();
        lenient().when(currentActorProvider.current()).thenReturn(new CurrentActor(20L, ActorRole.PROVIDER));
        service = new OwnershipConfirmationServiceImpl(
                confirmationRepository, confirmationMapper, auditLogService, currentActorProvider);
    }

    @Test
    void findAllReturnsMappedConfirmations() {
        when(currentActorProvider.current()).thenReturn(new CurrentActor(1L, ActorRole.ADMIN));
        OwnershipConfirmation entity = new OwnershipConfirmation(
                1L, 10L, 20L, "Matricula verificada", LocalDateTime.of(2026, 12, 5, 14, 0));
        when(confirmationRepository.findAll()).thenReturn(List.of(entity));

        List<OwnershipConfirmationResponseDto> result = service.findAll();

        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).getRequestId());
        assertEquals(20L, result.get(0).getProfessionalId());
        assertEquals("Matricula verificada", result.get(0).getNotes());
    }

    @Test
    void findByRequestIdReturnsConfirmationWhenExists() {
        OwnershipConfirmation entity = new OwnershipConfirmation(
                1L, 10L, 20L, "Propietario verificado", LocalDateTime.of(2026, 12, 5, 14, 0));
        when(confirmationRepository.findByRequestId(10L)).thenReturn(Optional.of(entity));

        OwnershipConfirmationResponseDto result = service.findByRequestId(10L);

        assertEquals(1L, result.getId());
        assertEquals(10L, result.getRequestId());
    }

    @Test
    void findByRequestIdThrowsNotFoundWhenMissing() {
        when(confirmationRepository.findByRequestId(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.findByRequestId(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void existsByRequestIdDelegatesToRepository() {
        OwnershipConfirmation entity = new OwnershipConfirmation(
                1L, 10L, 20L, "Propietario verificado", LocalDateTime.of(2026, 12, 5, 14, 0));
        when(confirmationRepository.findByRequestId(10L)).thenReturn(Optional.of(entity));
        when(confirmationRepository.findByRequestId(99L)).thenReturn(Optional.empty());

        assertTrue(service.existsByRequestId(10L));
        assertFalse(service.existsByRequestId(99L));
    }

    @Test
    void saveCreatesConfirmationAndRecordsAuditLog() {
        OwnershipConfirmationRequestDto request = new OwnershipConfirmationRequestDto(10L, 20L, "Tarjeta de propiedad OK");
        when(confirmationRepository.existsByRequestId(10L)).thenReturn(false);
        when(confirmationRepository.save(any(OwnershipConfirmation.class))).thenAnswer(invocation -> {
            OwnershipConfirmation saved = invocation.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        OwnershipConfirmationResponseDto result = service.save(request);

        assertEquals(5L, result.getId());
        assertEquals(10L, result.getRequestId());
        assertEquals(20L, result.getProfessionalId());
        assertEquals("Tarjeta de propiedad OK", result.getNotes());
        assertNotNull(result.getConfirmedAt());
        verify(auditLogService).record(20L, "OWNERSHIP_CONFIRMED", "technical-execution", "SUCCESS", null);
    }

    @Test
    void saveThrowsBadRequestWhenRequiredIdsMissing() {
        OwnershipConfirmationRequestDto missingRequest = new OwnershipConfirmationRequestDto(null, 20L, null);
        OwnershipConfirmationRequestDto missingProfessional = new OwnershipConfirmationRequestDto(10L, null, null);

        ResponseStatusException ex1 = assertThrows(ResponseStatusException.class, () -> service.save(missingRequest));
        ResponseStatusException ex2 = assertThrows(ResponseStatusException.class, () -> service.save(missingProfessional));

        assertEquals(HttpStatus.BAD_REQUEST, ex1.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, ex2.getStatusCode());
        verify(confirmationRepository, never()).save(any());
        verify(auditLogService, never()).record(any(), any(), any(), any(), any());
    }

    @Test
    void saveThrowsConflictWhenRequestAlreadyConfirmed() {
        OwnershipConfirmationRequestDto request = new OwnershipConfirmationRequestDto(10L, 20L, "Repetida");
        when(confirmationRepository.existsByRequestId(10L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.save(request));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(confirmationRepository, never()).save(any());
        verify(auditLogService, never()).record(any(), any(), any(), any(), any());
    }

    @Test
    void saveThrowsForbiddenWhenProviderDoesNotMatchTokenUser() {
        OwnershipConfirmationRequestDto request = new OwnershipConfirmationRequestDto(10L, 99L, "Suplantacion");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.save(request));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(confirmationRepository, never()).save(any());
    }
}
