package co.fixgo.execution.dto;

import java.time.LocalDateTime;

public class AuditLogResponseDto {

    private Long id;
    private Long userId;
    private String action;
    private String module;
    private String result;
    private LocalDateTime occurredAt;
    private String ipAddress;

    public AuditLogResponseDto() {
    }

    public AuditLogResponseDto(Long id, Long userId, String action, String module, String result,
            LocalDateTime occurredAt, String ipAddress) {
        this.id = id;
        this.userId = userId;
        this.action = action;
        this.module = module;
        this.result = result;
        this.occurredAt = occurredAt;
        this.ipAddress = ipAddress;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(LocalDateTime occurredAt) {
        this.occurredAt = occurredAt;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }
}
