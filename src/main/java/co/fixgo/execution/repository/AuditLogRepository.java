package co.fixgo.execution.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import co.fixgo.execution.model.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findAllByOrderByOccurredAtDesc();

    List<AuditLog> findByModuleOrderByOccurredAtDesc(String module);
}
