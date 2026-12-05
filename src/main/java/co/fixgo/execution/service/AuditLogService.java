package co.fixgo.execution.service;

import java.util.List;

import co.fixgo.execution.dto.AuditLogResponseDto;

public interface AuditLogService {

    void record(Long userId, String action, String module, String result, String ipAddress);

    List<AuditLogResponseDto> findAll();

    List<AuditLogResponseDto> findByModule(String module);
}
