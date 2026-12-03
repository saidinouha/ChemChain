package com.chemchain.model;

import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Alert raised when a reading or custody event violates a sample's integrity constraints.
 */
public class IntegrityAlert {

    private Long id;
    private Long sampleId;
    private Long readingId;
    private Long custodyEventId;
    private AlertType alertType;
    private AlertSeverity severity;
    private String message;
    private boolean resolved;
    private String resolvedBy;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;

    public IntegrityAlert() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSampleId() {
        return sampleId;
    }

    public void setSampleId(Long sampleId) {
        this.sampleId = sampleId;
    }

    public Long getReadingId() {
        return readingId;
    }

    public void setReadingId(Long readingId) {
        this.readingId = readingId;
    }

    public Long getCustodyEventId() {
        return custodyEventId;
    }

    public void setCustodyEventId(Long custodyEventId) {
        this.custodyEventId = custodyEventId;
    }

    public AlertType getAlertType() {
        return alertType;
    }

    public void setAlertType(AlertType alertType) {
        this.alertType = alertType;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(AlertSeverity severity) {
        this.severity = severity;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isResolved() {
        return resolved;
    }

    public void setResolved(boolean resolved) {
        this.resolved = resolved;
    }

    public String getResolvedBy() {
        return resolvedBy;
    }

    public void setResolvedBy(String resolvedBy) {
        this.resolvedBy = resolvedBy;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IntegrityAlert that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "IntegrityAlert{id=" + id + ", sampleId=" + sampleId + ", alertType=" + alertType
                + ", severity=" + severity + ", resolved=" + resolved + "}";
    }
}
