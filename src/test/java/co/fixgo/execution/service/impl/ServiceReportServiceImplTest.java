package co.fixgo.execution.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import co.fixgo.execution.client.WorkOrderClient;
import co.fixgo.execution.dto.ServiceReportRequestDto;
import co.fixgo.execution.dto.ServiceReportResponseDto;
import co.fixgo.execution.dto.WarrantyStatusResponseDto;
import co.fixgo.execution.mapper.ServiceReportMapper;
import co.fixgo.execution.model.ReportPhoto;
import co.fixgo.execution.model.ServiceReport;
import co.fixgo.execution.repository.ReportPhotoRepository;
import co.fixgo.execution.repository.ServiceReportRepository;
import co.fixgo.execution.security.ActorRole;
import co.fixgo.execution.security.CurrentActor;
import co.fixgo.execution.security.CurrentActorProvider;
import co.fixgo.execution.service.AuditLogService;

@ExtendWith(MockitoExtension.class)
class ServiceReportServiceImplTest {

    @Mock
    private ServiceReportRepository reportRepository;

    @Mock
    private ReportPhotoRepository reportPhotoRepository;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private WorkOrderClient workOrderClient;

    @Mock
    private CurrentActorProvider currentActorProvider;

    private ServiceReportMapper reportMapper;
    private ServiceReportServiceImpl service;

    @BeforeEach
    void setUp() {
        reportMapper = new ServiceReportMapper();
        lenient().when(currentActorProvider.current()).thenReturn(new CurrentActor(50L, ActorRole.PROVIDER));
        service = new ServiceReportServiceImpl(
                reportRepository, reportPhotoRepository, reportMapper, auditLogService, workOrderClient,
                currentActorProvider);
    }

    @Test
    void findByIdReturnsReportWithPhotosWhenFound() {
        LocalDateTime createdAt = LocalDateTime.now(ZoneOffset.UTC).minusDays(2);
        ServiceReport report = new ServiceReport(1L, 100L, 50L, 1, "Cambio de valvula", "Valvula 1/2", 85000.0, 30, createdAt);
        when(reportRepository.findById(1L)).thenReturn(Optional.of(report));
        when(reportPhotoRepository.findByReportIdOrderByIdAsc(1L))
                .thenReturn(List.of(new ReportPhoto(10L, 1L, "reports/100/photo1.jpg", createdAt)));

        ServiceReportResponseDto result = service.findById(1L);

        assertEquals(1L, result.getId());
        assertEquals(1, result.getCycle());
        assertTrue(result.getWarrantyActive());
        assertEquals(List.of("reports/100/photo1.jpg"), result.getPhotoReferences());
    }

    @Test
    void findByIdThrowsNotFoundWhenMissing() {
        when(reportRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.findById(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void findByRequestIdReturnsOrderedCyclesWithGroupedPhotos() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        ServiceReport cycle1 = new ServiceReport(1L, 100L, 50L, 1, "Trabajo 1", null, 50000.0, 30, now.minusDays(5));
        ServiceReport cycle2 = new ServiceReport(2L, 100L, 50L, 2, "Ajuste garantia", null, 0.0, 15, now);
        when(reportRepository.findByRequestIdOrderByCycleAsc(100L)).thenReturn(List.of(cycle1, cycle2));
        when(reportPhotoRepository.findByReportIdInOrderByIdAsc(List.of(1L, 2L)))
                .thenReturn(List.of(new ReportPhoto(1L, 2L, "reports/100/cycle2.jpg", now)));

        List<ServiceReportResponseDto> result = service.findByRequestId(100L);

        assertEquals(2, result.size());
        assertEquals(1, result.get(0).getCycle());
        assertTrue(result.get(0).getPhotoReferences().isEmpty());
        assertEquals(2, result.get(1).getCycle());
        assertEquals(List.of("reports/100/cycle2.jpg"), result.get(1).getPhotoReferences());
    }

    @Test
    void findLatestByRequestIdThrowsNotFoundWhenNoReportsExist() {
        when(reportRepository.findTopByRequestIdOrderByCycleDesc(100L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.findLatestByRequestId(100L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getWarrantyStatusReturnsEmptyStateWhenNoReportExists() {
        when(reportRepository.findTopByRequestIdOrderByCycleDesc(100L)).thenReturn(Optional.empty());

        WarrantyStatusResponseDto status = service.getWarrantyStatus(100L);

        assertEquals(100L, status.getRequestId());
        assertFalse(status.getHasReport());
        assertFalse(status.getWarrantyActive());
        assertNull(status.getLatestCycle());
    }

    @Test
    void getWarrantyStatusReturnsActiveStateForValidLatestReport() {
        ServiceReport latest = new ServiceReport(10L, 100L, 50L, 1, "Trabajo", null, 50000.0, 30,
                LocalDateTime.now(ZoneOffset.UTC).minusDays(3));
        when(reportRepository.findTopByRequestIdOrderByCycleDesc(100L)).thenReturn(Optional.of(latest));

        WarrantyStatusResponseDto status = service.getWarrantyStatus(100L);

        assertTrue(status.getHasReport());
        assertEquals(1, status.getLatestCycle());
        assertEquals(50L, status.getProfessionalId());
        assertEquals(30, status.getWarrantyDays());
        assertTrue(status.getWarrantyActive());
    }

    @Test
    void saveCreatesFirstCycleWithPhotosAuditAndWorkOrderNotification() {
        ServiceReportRequestDto request = new ServiceReportRequestDto(100L, 50L, "  Reparacion fuga  ", "Empaque", 90000.0, 30);
        request.setPhotoReferences(List.of("  reports/100/before.jpg  ", "reports/100/after.jpg"));
        when(reportRepository.findTopByRequestIdOrderByCycleDesc(100L)).thenReturn(Optional.empty());
        when(reportRepository.save(any(ServiceReport.class))).thenAnswer(invocation -> {
            ServiceReport saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        ServiceReportResponseDto result = service.save(request);

        assertEquals(10L, result.getId());
        assertEquals(1, result.getCycle());
        assertEquals("Reparacion fuga", result.getWorkDone());
        assertEquals(List.of("reports/100/before.jpg", "reports/100/after.jpg"), result.getPhotoReferences());
        assertTrue(result.getWarrantyActive());
        verify(reportPhotoRepository).saveAll(anyList());
        verify(auditLogService).record(50L, "REPORT_REGISTERED", "technical-execution", "SUCCESS", null);
        verify(workOrderClient).notifyReportRegistered(100L, 10L, 1, false);
    }

    @Test
    void saveReturnsExistingReportWhenRequestIsIdempotentRetryWithCycle() {
        ServiceReportRequestDto request = new ServiceReportRequestDto(100L, 50L, "Reparacion fuga", "Empaque", 90000.0, 0);
        request.setCycle(1);
        ServiceReport existing = new ServiceReport(10L, 100L, 50L, 1, "Reparacion fuga", "Empaque", 90000.0, 0,
                LocalDateTime.now(ZoneOffset.UTC));
        when(reportRepository.findByRequestIdAndCycle(100L, 1)).thenReturn(Optional.of(existing));
        when(reportPhotoRepository.findByReportIdOrderByIdAsc(10L)).thenReturn(List.of());

        ServiceReportResponseDto result = service.save(request);

        assertEquals(10L, result.getId());
        assertFalse(result.getWarrantyActive());
        verify(reportRepository, never()).save(any());
        verify(auditLogService, never()).record(any(), any(), any(), any(), any());
    }

    @Test
    void saveOpensNextCycleWhenWarrantyActiveAndSameProfessional() {
        ServiceReport latest = new ServiceReport(10L, 100L, 50L, 1, "Trabajo inicial", null, 120000.0, 30,
                LocalDateTime.now(ZoneOffset.UTC).minusDays(10));
        ServiceReportRequestDto request = new ServiceReportRequestDto(100L, 50L, "Garantia aplicada", null, 0.0, 15);
        when(reportRepository.findTopByRequestIdOrderByCycleDesc(100L)).thenReturn(Optional.of(latest));
        when(reportRepository.save(any(ServiceReport.class))).thenAnswer(invocation -> {
            ServiceReport saved = invocation.getArgument(0);
            saved.setId(11L);
            return saved;
        });

        ServiceReportResponseDto result = service.save(request);

        assertEquals(11L, result.getId());
        assertEquals(2, result.getCycle());
        verify(auditLogService).record(50L, "WARRANTY_REPORT_REGISTERED", "technical-execution", "SUCCESS", null);
        verify(workOrderClient).notifyReportRegistered(100L, 11L, 2, true);
    }

    @Test
    void saveThrowsConflictWhenReopeningWithDifferentProfessional() {
        when(currentActorProvider.current()).thenReturn(new CurrentActor(99L, ActorRole.PROVIDER));
        ServiceReport latest = new ServiceReport(10L, 100L, 50L, 1, "Trabajo inicial", null, 120000.0, 30,
                LocalDateTime.now(ZoneOffset.UTC).minusDays(2));
        ServiceReportRequestDto request = new ServiceReportRequestDto(100L, 99L, "Otro tecnico", null, 0.0, 15);
        when(reportRepository.findTopByRequestIdOrderByCycleDesc(100L)).thenReturn(Optional.of(latest));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.save(request));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(reportRepository, never()).save(any());
    }

    @Test
    void saveThrowsConflictWhenPreviousWarrantyIsZeroOrExpired() {
        ServiceReport zeroWarranty = new ServiceReport(10L, 100L, 50L, 1, "Sin garantia", null, 50000.0, 0,
                LocalDateTime.now(ZoneOffset.UTC).minusDays(1));
        ServiceReport expiredWarranty = new ServiceReport(11L, 101L, 50L, 1, "Expirada", null, 50000.0, 15,
                LocalDateTime.now(ZoneOffset.UTC).minusDays(20));

        when(reportRepository.findTopByRequestIdOrderByCycleDesc(100L)).thenReturn(Optional.of(zeroWarranty));
        when(reportRepository.findTopByRequestIdOrderByCycleDesc(101L)).thenReturn(Optional.of(expiredWarranty));

        ResponseStatusException ex1 = assertThrows(ResponseStatusException.class,
                () -> service.save(new ServiceReportRequestDto(100L, 50L, "Reabrir", null, 0.0, 10)));
        ResponseStatusException ex2 = assertThrows(ResponseStatusException.class,
                () -> service.save(new ServiceReportRequestDto(101L, 50L, "Reabrir", null, 0.0, 10)));

        assertEquals(HttpStatus.CONFLICT, ex1.getStatusCode());
        assertEquals(HttpStatus.CONFLICT, ex2.getStatusCode());
        verify(reportRepository, never()).save(any());
    }

    @Test
    void saveThrowsConflictWhenProvidedCycleDoesNotMatchExpectedNextCycle() {
        ServiceReport latest = new ServiceReport(10L, 100L, 50L, 1, "Trabajo inicial", null, 120000.0, 30,
                LocalDateTime.now(ZoneOffset.UTC).minusDays(5));
        ServiceReportRequestDto request = new ServiceReportRequestDto(100L, 50L, "Garantia", null, 0.0, 15);
        request.setCycle(3);
        when(reportRepository.findByRequestIdAndCycle(100L, 3)).thenReturn(Optional.empty());
        when(reportRepository.findTopByRequestIdOrderByCycleDesc(100L)).thenReturn(Optional.of(latest));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.save(request));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(reportRepository, never()).save(any());
    }

    @Test
    void saveThrowsBadRequestForInvalidFieldsOrInvalidPhotoReferences() {
        ServiceReportRequestDto blankWorkDone = new ServiceReportRequestDto(100L, 50L, "   ", null, 10000.0, 10);
        ServiceReportRequestDto negativeValue = new ServiceReportRequestDto(100L, 50L, "Trabajo", null, -1.0, 10);
        ServiceReportRequestDto warrantyTooHigh = new ServiceReportRequestDto(100L, 50L, "Trabajo", null, 10000.0, 366);
        ServiceReportRequestDto invalidCycle = new ServiceReportRequestDto(100L, 50L, "Trabajo", null, 10000.0, 10);
        invalidCycle.setCycle(0);
        ServiceReportRequestDto blankPhoto = new ServiceReportRequestDto(100L, 50L, "Trabajo", null, 10000.0, 10);
        blankPhoto.setPhotoReferences(Arrays.asList("   "));

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.save(blankWorkDone)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.save(negativeValue)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.save(warrantyTooHigh)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.save(invalidCycle)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.save(blankPhoto)).getStatusCode());
        verify(reportRepository, never()).save(any());
    }

    @Test
    void saveRejectsNonProviderOrMismatchedProfessionalAndReadsCheckOwnership() {
        when(currentActorProvider.current()).thenReturn(new CurrentActor(10L, ActorRole.CLIENT));
        ServiceReportRequestDto ownReq = new ServiceReportRequestDto(100L, 50L, "Trabajo", null, 50000.0, 15);
        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> service.save(ownReq)).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> service.getWarrantyStatus(100L)).getStatusCode());

        when(currentActorProvider.current()).thenReturn(new CurrentActor(50L, ActorRole.PROVIDER));
        ServiceReport otherReport = new ServiceReport(1L, 100L, 99L, 1, "Trabajo", null, 50000.0, 15,
                LocalDateTime.now(ZoneOffset.UTC));
        when(reportRepository.findById(1L)).thenReturn(Optional.of(otherReport));
        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> service.findById(1L)).getStatusCode());
    }
}
