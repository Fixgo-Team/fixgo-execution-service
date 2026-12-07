package co.fixgo.execution.service;

import java.util.List;

import co.fixgo.execution.dto.ServiceReportRequestDto;
import co.fixgo.execution.dto.ServiceReportResponseDto;
import co.fixgo.execution.dto.WarrantyStatusResponseDto;

public interface ServiceReportService {

    List<ServiceReportResponseDto> findAll();

    ServiceReportResponseDto findById(Long id);

    List<ServiceReportResponseDto> findByRequestId(Long requestId);

    ServiceReportResponseDto findLatestByRequestId(Long requestId);

    WarrantyStatusResponseDto getWarrantyStatus(Long requestId);

    ServiceReportResponseDto save(ServiceReportRequestDto objRequest);
}
