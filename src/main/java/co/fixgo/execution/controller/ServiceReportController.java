package co.fixgo.execution.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import co.fixgo.execution.dto.ServiceReportRequestDto;
import co.fixgo.execution.dto.ServiceReportResponseDto;
import co.fixgo.execution.dto.WarrantyStatusResponseDto;
import co.fixgo.execution.service.ServiceReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/service-reports")
@Tag(name = "Service Reports", description = "Informes de cierre de servicio, evidencia fotografica y vigencia de garantia (RF5.2, RF5.3)")
public class ServiceReportController {

    private final ServiceReportService reportService;

    public ServiceReportController(ServiceReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    @Operation(summary = "Listar informes de servicio")
    public List<ServiceReportResponseDto> findAll() {
        return reportService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar informe por ID")
    public ServiceReportResponseDto findById(@PathVariable Long id) {
        return reportService.findById(id);
    }

    @GetMapping("/request/{requestId}")
    @Operation(summary = "Listar informes por solicitud")
    public List<ServiceReportResponseDto> findByRequestId(@PathVariable Long requestId) {
        return reportService.findByRequestId(requestId);
    }

    @GetMapping("/request/{requestId}/latest")
    @Operation(summary = "Obtener ultimo informe de una solicitud")
    public ServiceReportResponseDto findLatestByRequestId(@PathVariable Long requestId) {
        return reportService.findLatestByRequestId(requestId);
    }

    @GetMapping("/request/{requestId}/warranty-status")
    @Operation(summary = "Consultar estado de garantia", description = "Calcula si la garantia del ultimo ciclo de ejecucion sigue vigente a la fecha actual.")
    public WarrantyStatusResponseDto getWarrantyStatus(@PathVariable Long requestId) {
        return reportService.getWarrantyStatus(requestId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar informe de servicio", description = "Registra un nuevo ciclo de cierre con trabajo realizado, materiales, valor final, dias de garantia y fotos.")
    public ServiceReportResponseDto save(@RequestBody ServiceReportRequestDto objRequest) {
        return reportService.save(objRequest);
    }
}
