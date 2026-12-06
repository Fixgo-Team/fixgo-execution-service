package co.fixgo.execution.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import co.fixgo.execution.dto.AuditLogResponseDto;
import co.fixgo.execution.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/audit-logs")
@Tag(name = "Audit Logs", description = "Consulta de registros de auditoria de ejecucion tecnica (RF7.1, BD-06)")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @Operation(summary = "Listar registros de auditoria", description = "Lista todos los registros de auditoria o los filtra por modulo.")
    public List<AuditLogResponseDto> find(@RequestParam(required = false) String module) {
        return auditLogService.findByModule(module);
    }
}
