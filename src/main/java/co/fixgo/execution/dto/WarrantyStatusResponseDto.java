package co.fixgo.execution.dto;

import java.time.LocalDateTime;

public class WarrantyStatusResponseDto {

    private Long requestId;
    private Boolean hasReport;
    private Integer latestCycle;
    private Long professionalId;
    private Integer warrantyDays;
    private LocalDateTime warrantyExpiresAt;
    private Boolean warrantyActive;

    public WarrantyStatusResponseDto() {
    }

    public WarrantyStatusResponseDto(Long requestId, Boolean hasReport, Integer latestCycle, Long professionalId,
            Integer warrantyDays, LocalDateTime warrantyExpiresAt, Boolean warrantyActive) {
        this.requestId = requestId;
        this.hasReport = hasReport;
        this.latestCycle = latestCycle;
        this.professionalId = professionalId;
        this.warrantyDays = warrantyDays;
        this.warrantyExpiresAt = warrantyExpiresAt;
        this.warrantyActive = warrantyActive;
    }

    public Long getRequestId() {
        return requestId;
    }

    public void setRequestId(Long requestId) {
        this.requestId = requestId;
    }

    public Boolean getHasReport() {
        return hasReport;
    }

    public void setHasReport(Boolean hasReport) {
        this.hasReport = hasReport;
    }

    public Integer getLatestCycle() {
        return latestCycle;
    }

    public void setLatestCycle(Integer latestCycle) {
        this.latestCycle = latestCycle;
    }

    public Long getProfessionalId() {
        return professionalId;
    }

    public void setProfessionalId(Long professionalId) {
        this.professionalId = professionalId;
    }

    public Integer getWarrantyDays() {
        return warrantyDays;
    }

    public void setWarrantyDays(Integer warrantyDays) {
        this.warrantyDays = warrantyDays;
    }

    public LocalDateTime getWarrantyExpiresAt() {
        return warrantyExpiresAt;
    }

    public void setWarrantyExpiresAt(LocalDateTime warrantyExpiresAt) {
        this.warrantyExpiresAt = warrantyExpiresAt;
    }

    public Boolean getWarrantyActive() {
        return warrantyActive;
    }

    public void setWarrantyActive(Boolean warrantyActive) {
        this.warrantyActive = warrantyActive;
    }
}
