package com.chemchain.service;

import com.chemchain.dao.ChemicalSampleDao;
import com.chemchain.dao.FacilityDao;
import com.chemchain.dao.IntegrityAlertDao;
import com.chemchain.dao.IntegrityReadingDao;
import com.chemchain.dao.jdbc.TransactionManager;
import com.chemchain.model.ChemicalSample;
import com.chemchain.model.IntegrityAlert;
import com.chemchain.model.IntegrityReading;
import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;
import com.chemchain.model.enums.IntegrityStatus;
import com.chemchain.model.enums.SampleStatus;
import com.chemchain.service.exception.NotFoundException;
import com.chemchain.service.exception.ValidationException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Evaluates simulated or manual telemetry readings against sample thresholds and generates alerts on violations.
 */
public class IntegrityMonitoringService {

    private static final BigDecimal ABS_ZERO_C = new BigDecimal("-273.15");
    private static final BigDecimal MAX_PLAUSIBLE_TEMP_C = new BigDecimal("1000.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final IntegrityReadingDao readingDao;
    private final IntegrityAlertDao alertDao;
    private final ChemicalSampleDao sampleDao;
    private final FacilityDao facilityDao;
    private final TransactionManager transactionManager;

    public IntegrityMonitoringService(IntegrityReadingDao readingDao,
                                      IntegrityAlertDao alertDao,
                                      ChemicalSampleDao sampleDao,
                                      FacilityDao facilityDao,
                                      TransactionManager transactionManager) {
        this.readingDao = readingDao;
        this.alertDao = alertDao;
        this.sampleDao = sampleDao;
        this.facilityDao = facilityDao;
        this.transactionManager = transactionManager;
    }

    public List<IntegrityReading> getReadingsForSample(long sampleId) {
        if (sampleDao.findById(sampleId).isEmpty()) {
            throw new NotFoundException("Chemical sample not found: id=" + sampleId);
        }
        return readingDao.findBySampleId(sampleId);
    }

    public List<IntegrityReading> getAllReadings() {
        return readingDao.findAll();
    }

    /**
     * Validates and persists an environmental/seal reading, evaluates integrity limits,
     * and atomically creates non-duplicate open alerts when thresholds are breached.
     */
    public IntegrityReading recordReading(IntegrityReading reading) {
        ValidationHelper.requireNonNull(reading, "Integrity reading");
        Long sampleId = ValidationHelper.requireNonNull(reading.getSampleId(), "Sample ID");
        String sensorId = ValidationHelper.requireNonBlank(reading.getSensorId(), "Sensor ID", 64);
        BigDecimal tempC = ValidationHelper.requireNonNull(reading.getTemperatureC(), "Temperature");
        BigDecimal humidityPct = ValidationHelper.requireNonNull(reading.getHumidityPct(), "Humidity");

        if (tempC.compareTo(ABS_ZERO_C) < 0 || tempC.compareTo(MAX_PLAUSIBLE_TEMP_C) > 0) {
            throw new ValidationException("Temperature must be between -273.15 C and 1000.00 C");
        }
        if (humidityPct.compareTo(BigDecimal.ZERO) < 0 || humidityPct.compareTo(HUNDRED) > 0) {
            throw new ValidationException("Humidity must be between 0 and 100%");
        }

        ChemicalSample sample = sampleDao.findById(sampleId)
                .orElseThrow(() -> new NotFoundException("Chemical sample not found: id=" + sampleId));

        Long facilityId = reading.getFacilityId() != null ? reading.getFacilityId() : sample.getCurrentFacilityId();
        if (facilityDao.findById(facilityId).isEmpty()) {
            throw new NotFoundException("Facility not found: id=" + facilityId);
        }

        boolean tempViolation = tempC.compareTo(sample.getMinTempC()) < 0
                || tempC.compareTo(sample.getMaxTempC()) > 0;
        boolean humidityViolation = humidityPct.compareTo(sample.getMaxHumidityPct()) > 0;
        boolean sealViolation = !reading.isSealIntact();
        boolean anyBreach = tempViolation || humidityViolation || sealViolation;

        IntegrityReading toSave = new IntegrityReading();
        toSave.setSampleId(sampleId);
        toSave.setFacilityId(facilityId);
        toSave.setSensorId(sensorId);
        toSave.setTemperatureC(tempC);
        toSave.setHumidityPct(humidityPct);
        toSave.setSealIntact(reading.isSealIntact());
        toSave.setIntegrityStatus(anyBreach ? IntegrityStatus.BREACH : IntegrityStatus.OK);
        toSave.setRecordedAt(reading.getRecordedAt() != null
                ? reading.getRecordedAt()
                : LocalDateTime.now().withNano(0));

        return transactionManager.executeInTransaction(conn -> {
            IntegrityReading savedReading = readingDao.create(conn, toSave);

            if (tempViolation) {
                createAlertIfNotOpen(conn, sample, savedReading.getId(),
                        AlertType.TEMPERATURE_EXCURSION, AlertSeverity.HIGH,
                        "Temperature " + tempC + " C outside allowed range ["
                                + sample.getMinTempC() + ", " + sample.getMaxTempC()
                                + "] C for sample " + sample.getSampleCode() + ".");
            }
            if (humidityViolation) {
                createAlertIfNotOpen(conn, sample, savedReading.getId(),
                        AlertType.HUMIDITY_EXCURSION, AlertSeverity.MEDIUM,
                        "Humidity " + humidityPct + "% exceeded max threshold "
                                + sample.getMaxHumidityPct() + "% for sample " + sample.getSampleCode() + ".");
            }
            if (sealViolation) {
                createAlertIfNotOpen(conn, sample, savedReading.getId(),
                        AlertType.SEAL_TAMPERED, AlertSeverity.CRITICAL,
                        "Seal integrity reported broken by sensor " + sensorId
                                + " for sample " + sample.getSampleCode() + ".");
            }

            if (anyBreach
                    && sample.getStatus() != SampleStatus.QUARANTINED
                    && sample.getStatus() != SampleStatus.DISPOSED) {
                sampleDao.updateStatus(conn, sampleId, SampleStatus.COMPROMISED);
            }

            return savedReading;
        });
    }

    private void createAlertIfNotOpen(Connection conn,
                                      ChemicalSample sample,
                                      long readingId,
                                      AlertType alertType,
                                      AlertSeverity severity,
                                      String message) {
        if (alertDao.existsOpenAlert(conn, sample.getId(), alertType)) {
            return;
        }
        IntegrityAlert alert = new IntegrityAlert();
        alert.setSampleId(sample.getId());
        alert.setReadingId(readingId);
        alert.setAlertType(alertType);
        alert.setSeverity(severity);
        alert.setMessage(message);
        alert.setResolved(false);
        alertDao.create(conn, alert);
    }
}
