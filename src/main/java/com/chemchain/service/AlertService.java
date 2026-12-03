package com.chemchain.service;

import com.chemchain.dao.ChemicalSampleDao;
import com.chemchain.dao.IntegrityAlertDao;
import com.chemchain.model.IntegrityAlert;
import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;
import com.chemchain.service.exception.ConflictException;
import com.chemchain.service.exception.NotFoundException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Business service for querying and resolving sample integrity alerts.
 */
public class AlertService {

    private final IntegrityAlertDao alertDao;
    private final ChemicalSampleDao sampleDao;

    public AlertService(IntegrityAlertDao alertDao, ChemicalSampleDao sampleDao) {
        this.alertDao = alertDao;
        this.sampleDao = sampleDao;
    }

    public List<IntegrityAlert> getAllAlerts() {
        return alertDao.findAll(null);
    }

    public List<IntegrityAlert> getAlerts(AlertSeverity severity, AlertType alertType, Boolean resolved) {
        return alertDao.findByFilters(severity, alertType, resolved);
    }

    public List<IntegrityAlert> getAlertsBySample(long sampleId) {
        if (sampleDao.findById(sampleId).isEmpty()) {
            throw new NotFoundException("Chemical sample not found: id=" + sampleId);
        }
        return alertDao.findBySampleId(sampleId);
    }

    public IntegrityAlert getAlertById(long id) {
        return alertDao.findById(id)
                .orElseThrow(() -> new NotFoundException("Integrity alert not found: id=" + id));
    }

    public IntegrityAlert resolveAlert(long alertId, String resolvedBy) {
        String validResolver = ValidationHelper.requireNonBlank(resolvedBy, "Resolved by", 100);
        IntegrityAlert existing = getAlertById(alertId);
        if (existing.isResolved()) {
            throw new ConflictException("Integrity alert id=" + alertId + " is already resolved");
        }

        boolean updated = alertDao.resolve(alertId, validResolver, LocalDateTime.now().withNano(0));
        if (!updated) {
            throw new ConflictException("Integrity alert id=" + alertId + " could not be resolved");
        }
        return getAlertById(alertId);
    }
}
