package co.fixgo.execution.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import co.fixgo.execution.dto.AuditLogResponseDto;
import co.fixgo.execution.model.AuditLog;
import co.fixgo.execution.repository.AuditLogRepository;
import co.fixgo.execution.security.ActorRole;
import co.fixgo.execution.security.CurrentActor;
import co.fixgo.execution.security.CurrentActorProvider;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceImplTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private CurrentActorProvider currentActorProvider;

    private AuditLogServiceImpl service;

    @BeforeEach
    void setUp() {
        lenient().when(currentActorProvider.current()).thenReturn(new CurrentActor(1L, ActorRole.ADMIN));
        service = new AuditLogServiceImpl(auditLogRepository, currentActorProvider);
    }

    @Test
    void recordSavesAuditEntryWithUtcTimestamp() {
        service.record(50L, "REPORT_REGISTERED", "technical-execution", "SUCCESS", "127.0.0.1");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLog saved = captor.getValue();
        assertEquals(50L, saved.getUserId());
        assertEquals("REPORT_REGISTERED", saved.getAction());
        assertEquals("technical-execution", saved.getModule());
        assertEquals("SUCCESS", saved.getResult());
        assertEquals("127.0.0.1", saved.getIpAddress());
        assertNotNull(saved.getOccurredAt());
    }

    @Test
    void findByModuleReturnsAllWhenModuleBlankAndFiltersWhenPresent() {
        AuditLog entry = new AuditLog(1L, 50L, "REPORT_REGISTERED", "technical-execution", "SUCCESS",
                LocalDateTime.now(ZoneOffset.UTC), null);
        when(auditLogRepository.findAllByOrderByOccurredAtDesc()).thenReturn(List.of(entry));
        when(auditLogRepository.findByModuleOrderByOccurredAtDesc("technical-execution")).thenReturn(List.of(entry));

        List<AuditLogResponseDto> allResult = service.findByModule("  ");
        List<AuditLogResponseDto> filteredResult = service.findByModule(" technical-execution ");

        assertEquals(1, allResult.size());
        assertEquals(1, filteredResult.size());
        assertEquals("REPORT_REGISTERED", filteredResult.get(0).getAction());
    }

    @Test
    void findByModuleRejectsNonAdminActor() {
        when(currentActorProvider.current()).thenReturn(new CurrentActor(50L, ActorRole.PROVIDER));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.findByModule(null));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}
