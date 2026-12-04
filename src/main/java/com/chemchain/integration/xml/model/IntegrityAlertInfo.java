package com.chemchain.integration.xml.model;

import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

import java.time.LocalDateTime;

/**
 * JAXB representation of an integrity alert in a sample manifest.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(propOrder = {
        "id",
        "alertType",
        "severity",
        "message",
        "createdAt",
        "resolved",
        "resolvedBy",
        "resolvedAt"
})
public class IntegrityAlertInfo {

    private Long id;

    @XmlElement(required = true)
    private AlertType alertType;

    @XmlElement(required = true)
    private AlertSeverity severity;

    @XmlElement(required = true)
    private String message;

    @XmlElement(required = true)
    private LocalDateTime createdAt;

    private boolean resolved;
    private String resolvedBy;
    private LocalDateTime resolvedAt;

    public IntegrityAlertInfo() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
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
}
