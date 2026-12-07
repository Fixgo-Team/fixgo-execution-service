package co.fixgo.execution.service.impl;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import co.fixgo.execution.service.ServiceReportService;

@Service
public class ServiceReportServiceImpl implements ServiceReportService {

    private static final int MAX_WARRANTY_DAYS = 365;
    private static final int MAX_PHOTO_REFERENCE_LENGTH = 500;

    private final ServiceReportRepository reportRepository;
    private final ReportPhotoRepository reportPhotoRepository;
    private final ServiceReportMapper reportMapper;
    private final AuditLogService auditLogService;
    private final WorkOrderClient workOrderClient;
    private final CurrentActorProvider currentActorProvider;

    public ServiceReportServiceImpl(
            ServiceReportRepository reportRepository,
            ReportPhotoRepository reportPhotoRepository,
            ServiceReportMapper reportMapper,
            AuditLogService auditLogService,
            WorkOrderClient workOrderClient,
            CurrentActorProvider currentActorProvider) {
        this.reportRepository = reportRepository;
        this.reportPhotoRepository = reportPhotoRepository;
        this.reportMapper = reportMapper;
        this.auditLogService = auditLogService;
        this.workOrderClient = workOrderClient;
        this.currentActorProvider = currentActorProvider;
    }

    @Override
    public List<ServiceReportResponseDto> findAll() {
        currentActorProvider.current().requireRole(ActorRole.ADMIN);
        return mapReports(reportRepository.findAll());
    }

    @Override
    public ServiceReportResponseDto findById(Long id) {
        CurrentActor actor = currentActorProvider.current();
        actor.requireRole(ActorRole.ADMIN, ActorRole.SERVICE, ActorRole.PROVIDER);
        ServiceReport objReport = reportRepository.findById(id).orElse(null);
        if (objReport == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Informe " + id + " no encontrado");
        }
        actor.requireOwnerOrRoles(objReport.getProfessionalId(), ActorRole.PROVIDER,
                ActorRole.ADMIN, ActorRole.SERVICE);
        return mapReport(objReport);
    }

    @Override
    public List<ServiceReportResponseDto> findByRequestId(Long requestId) {
        CurrentActor actor = currentActorProvider.current();
        actor.requireRole(ActorRole.ADMIN, ActorRole.SERVICE, ActorRole.PROVIDER);
        List<ServiceReport> reports = reportRepository.findByRequestIdOrderByCycleAsc(requestId);
        for (ServiceReport report : reports) {
            actor.requireOwnerOrRoles(report.getProfessionalId(), ActorRole.PROVIDER,
                    ActorRole.ADMIN, ActorRole.SERVICE);
        }
        return mapReports(reports);
    }

    @Override
    public ServiceReportResponseDto findLatestByRequestId(Long requestId) {
        CurrentActor actor = currentActorProvider.current();
        actor.requireRole(ActorRole.ADMIN, ActorRole.SERVICE, ActorRole.PROVIDER);
        ServiceReport objReport = reportRepository.findTopByRequestIdOrderByCycleDesc(requestId).orElse(null);
        if (objReport == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "La solicitud " + requestId + " no tiene informes");
        }
        actor.requireOwnerOrRoles(objReport.getProfessionalId(), ActorRole.PROVIDER,
                ActorRole.ADMIN, ActorRole.SERVICE);
        return mapReport(objReport);
    }

    @Override
    public WarrantyStatusResponseDto getWarrantyStatus(Long requestId) {
        CurrentActor actor = currentActorProvider.current();
        actor.requireRole(ActorRole.ADMIN, ActorRole.SERVICE, ActorRole.PROVIDER);
        ServiceReport latestReport = reportRepository.findTopByRequestIdOrderByCycleDesc(requestId).orElse(null);
        if (latestReport != null) {
            actor.requireOwnerOrRoles(latestReport.getProfessionalId(), ActorRole.PROVIDER,
                    ActorRole.ADMIN, ActorRole.SERVICE);
        }
        return reportMapper.toWarrantyStatusDto(requestId, latestReport);
    }

    @Override
    @Transactional
    public ServiceReportResponseDto save(ServiceReportRequestDto objRequest) {
        CurrentActor actor = currentActorProvider.current();
        actor.requireRole(ActorRole.PROVIDER);
        List<String> sanitizedPhotos = validateAndNormalize(objRequest);
        actor.requireOwnerOrRoles(objRequest.getProfessionalId(), ActorRole.PROVIDER);

        if (objRequest.getCycle() != null) {
            ServiceReport objExisting = reportRepository
                    .findByRequestIdAndCycle(objRequest.getRequestId(), objRequest.getCycle()).orElse(null);
            if (objExisting != null) {
                return mapReport(objExisting);
            }
        }

        ServiceReport objLatest = reportRepository.findTopByRequestIdOrderByCycleDesc(objRequest.getRequestId())
                .orElse(null);
        int cycle = 1;
        boolean reopenedUnderWarranty = false;
        if (objLatest != null) {
            if (!objLatest.getProfessionalId().equals(objRequest.getProfessionalId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La reapertura por garantia de la solicitud " + objRequest.getRequestId()
                                + " debe realizarse con el mismo profesional (" + objLatest.getProfessionalId() + ")");
            }
            LocalDateTime expiresAt = reportMapper.calculateWarrantyExpiresAt(objLatest);
            boolean warrantyActive = reportMapper.isWarrantyActive(objLatest, expiresAt);
            if (!warrantyActive) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La solicitud " + objRequest.getRequestId()
                                + " ya tiene informe y su garantia no esta vigente: no se puede abrir un nuevo ciclo");
            }
            cycle = objLatest.getCycle() + 1;
            reopenedUnderWarranty = true;
        }

        if (objRequest.getCycle() != null && objRequest.getCycle() != cycle) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El ciclo esperado para la solicitud " + objRequest.getRequestId() + " es " + cycle);
        }

        ServiceReport objReport = reportMapper.toEntity(objRequest, cycle);
        ServiceReport objSaved = reportRepository.save(objReport);
        saveReportPhotos(objSaved.getId(), sanitizedPhotos);

        String action = reopenedUnderWarranty ? "WARRANTY_REPORT_REGISTERED" : "REPORT_REGISTERED";
        auditLogService.record(actor.userId(), action, "technical-execution", "SUCCESS", null);

        workOrderClient.notifyReportRegistered(
                objSaved.getRequestId(), objSaved.getId(), objSaved.getCycle(), reopenedUnderWarranty);

        return reportMapper.toResponseDto(objSaved, sanitizedPhotos);
    }

    private ServiceReportResponseDto mapReport(ServiceReport report) {
        List<String> photoRefs = reportPhotoRepository.findByReportIdOrderByIdAsc(report.getId())
                .stream()
                .map(ReportPhoto::getPhotoReference)
                .toList();
        return reportMapper.toResponseDto(report, photoRefs);
    }

    private List<ServiceReportResponseDto> mapReports(List<ServiceReport> reports) {
        if (reports.isEmpty()) {
            return List.of();
        }
        List<Long> reportIds = reports.stream().map(ServiceReport::getId).toList();
        Map<Long, List<String>> photosByReportId = reportPhotoRepository.findByReportIdInOrderByIdAsc(reportIds)
                .stream()
                .collect(Collectors.groupingBy(
                        ReportPhoto::getReportId,
                        Collectors.mapping(ReportPhoto::getPhotoReference, Collectors.toList())));
        return reports.stream()
                .map(report -> reportMapper.toResponseDto(
                        report, photosByReportId.getOrDefault(report.getId(), List.of())))
                .toList();
    }

    private void saveReportPhotos(Long reportId, List<String> photoReferences) {
        if (photoReferences.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        List<ReportPhoto> entities = new ArrayList<>(photoReferences.size());
        for (String ref : photoReferences) {
            ReportPhoto photo = new ReportPhoto();
            photo.setReportId(reportId);
            photo.setPhotoReference(ref);
            photo.setCreatedAt(now);
            entities.add(photo);
        }
        reportPhotoRepository.saveAll(entities);
    }

    private List<String> validateAndNormalize(ServiceReportRequestDto objRequest) {
        if (objRequest.getRequestId() == null || objRequest.getProfessionalId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "requestId y professionalId son obligatorios");
        }
        if (objRequest.getWorkDone() == null || objRequest.getWorkDone().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "workDone es obligatorio");
        }
        if (objRequest.getFinalValue() == null || objRequest.getFinalValue() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "finalValue es obligatorio y no puede ser negativo");
        }
        if (objRequest.getCycle() != null && objRequest.getCycle() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cycle debe ser mayor o igual a 1");
        }
        if (objRequest.getWarrantyDays() == null || objRequest.getWarrantyDays() < 0
                || objRequest.getWarrantyDays() > MAX_WARRANTY_DAYS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "warrantyDays debe estar entre 0 y " + MAX_WARRANTY_DAYS);
        }
        if (objRequest.getPhotoReferences() == null || objRequest.getPhotoReferences().isEmpty()) {
            return List.of();
        }
        List<String> normalized = new ArrayList<>(objRequest.getPhotoReferences().size());
        for (String rawRef : objRequest.getPhotoReferences()) {
            if (rawRef == null || rawRef.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Cada referencia de foto debe ser un texto no vacio");
            }
            String trimmed = rawRef.trim();
            if (trimmed.length() > MAX_PHOTO_REFERENCE_LENGTH) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La referencia de foto supera el maximo de " + MAX_PHOTO_REFERENCE_LENGTH + " caracteres");
            }
            normalized.add(trimmed);
        }
        return List.copyOf(normalized);
    }
}
