package co.fixgo.execution.service.impl;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.stereotype.Service;

import co.fixgo.execution.dto.AuditLogResponseDto;
import co.fixgo.execution.model.AuditLog;
import co.fixgo.execution.repository.AuditLogRepository;
import co.fixgo.execution.service.AuditLogService;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public void record(Long userId, String action, String module, String result, String ipAddress) {
        AuditLog entry = new AuditLog();
        entry.setUserId(userId);
        entry.setAction(action);
        entry.setModule(module);
        entry.setResult(result);
        entry.setOccurredAt(LocalDateTime.now(ZoneOffset.UTC));
        entry.setIpAddress(ipAddress);
        auditLogRepository.save(entry);
    }

    @Override
    public List<AuditLogResponseDto> findAll() {
        return toResponseList(auditLogRepository.findAllByOrderByOccurredAtDesc());
    }

    @Override
    public List<AuditLogResponseDto> findByModule(String module) {
        if (module == null || module.isBlank()) {
            return findAll();
        }
        return toResponseList(auditLogRepository.findByModuleOrderByOccurredAtDesc(module.trim()));
    }

    private List<AuditLogResponseDto> toResponseList(List<AuditLog> entries) {
        return entries.stream()
                .map(entry -> new AuditLogResponseDto(
                        entry.getId(),
                        entry.getUserId(),
                        entry.getAction(),
                        entry.getModule(),
                        entry.getResult(),
                        entry.getOccurredAt(),
                        entry.getIpAddress()))
                .toList();
    }
}
