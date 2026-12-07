package co.fixgo.execution.mapper;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import co.fixgo.execution.dto.ServiceReportRequestDto;
import co.fixgo.execution.dto.ServiceReportResponseDto;
import co.fixgo.execution.dto.WarrantyStatusResponseDto;
import co.fixgo.execution.model.ServiceReport;

@Component
public class ServiceReportMapper {

    public ServiceReport toEntity(ServiceReportRequestDto objRequest, Integer cycle) {
        ServiceReport objReport = new ServiceReport();
        objReport.setRequestId(objRequest.getRequestId());
        objReport.setProfessionalId(objRequest.getProfessionalId());
        objReport.setCycle(cycle);
        objReport.setWorkDone(objRequest.getWorkDone().trim());
        objReport.setMaterials(objRequest.getMaterials());
        objReport.setFinalValue(objRequest.getFinalValue());
        objReport.setWarrantyDays(objRequest.getWarrantyDays());
        objReport.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        return objReport;
    }

    public ServiceReportResponseDto toResponseDto(ServiceReport objReport) {
        return toResponseDto(objReport, List.of());
    }

    public ServiceReportResponseDto toResponseDto(ServiceReport objReport, List<String> photoReferences) {
        LocalDateTime expiresAt = calculateWarrantyExpiresAt(objReport);
        boolean active = isWarrantyActive(objReport, expiresAt);
        return new ServiceReportResponseDto(
                objReport.getId(),
                objReport.getRequestId(),
                objReport.getProfessionalId(),
                objReport.getCycle(),
                objReport.getWorkDone(),
                objReport.getMaterials(),
                objReport.getFinalValue(),
                objReport.getWarrantyDays(),
                objReport.getCreatedAt(),
                expiresAt,
                active,
                photoReferences);
    }

    public WarrantyStatusResponseDto toWarrantyStatusDto(Long requestId, ServiceReport latestReport) {
        if (latestReport == null) {
            return new WarrantyStatusResponseDto(requestId, false, null, null, null, null, false);
        }
        LocalDateTime expiresAt = calculateWarrantyExpiresAt(latestReport);
        boolean active = isWarrantyActive(latestReport, expiresAt);
        return new WarrantyStatusResponseDto(
                requestId,
                true,
                latestReport.getCycle(),
                latestReport.getProfessionalId(),
                latestReport.getWarrantyDays(),
                expiresAt,
                active);
    }

    public LocalDateTime calculateWarrantyExpiresAt(ServiceReport report) {
        return report.getCreatedAt().plusDays(report.getWarrantyDays());
    }

    public boolean isWarrantyActive(ServiceReport report, LocalDateTime expiresAt) {
        return report.getWarrantyDays() > 0 && !LocalDateTime.now(ZoneOffset.UTC).isAfter(expiresAt);
    }

    public List<ServiceReportResponseDto> toResponseDtoList(List<ServiceReport> objReports) {
        List<ServiceReportResponseDto> objList = new ArrayList<>();
        for (ServiceReport objReport : objReports) {
            objList.add(toResponseDto(objReport));
        }
        return objList;
    }
}
