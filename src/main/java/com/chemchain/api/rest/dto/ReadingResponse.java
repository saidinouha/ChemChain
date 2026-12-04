package com.chemchain.api.rest.dto;

import com.chemchain.model.enums.IntegrityStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response payload representing a persisted integrity reading.
 */
public class ReadingResponse {

    private Long id;
    private Long sampleId;
    private Long facilityId;
    private String sensorId;
    private BigDecimal temperatureC;
    private BigDecimal humidityPct;
    private boolean sealIntact;
    private IntegrityStatus integrityStatus;
    private LocalDateTime recordedAt;

    public ReadingResponse() {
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

    public Long getFacilityId() {
        return facilityId;
    }

    public void setFacilityId(Long facilityId) {
        this.facilityId = facilityId;
    }

    public String getSensorId() {
        return sensorId;
    }

    public void setSensorId(String sensorId) {
        this.sensorId = sensorId;
    }

    public BigDecimal getTemperatureC() {
        return temperatureC;
    }

    public void setTemperatureC(BigDecimal temperatureC) {
        this.temperatureC = temperatureC;
    }

    public BigDecimal getHumidityPct() {
        return humidityPct;
    }

    public void setHumidityPct(BigDecimal humidityPct) {
        this.humidityPct = humidityPct;
    }

    public boolean isSealIntact() {
        return sealIntact;
    }

    public void setSealIntact(boolean sealIntact) {
        this.sealIntact = sealIntact;
    }

    public IntegrityStatus getIntegrityStatus() {
        return integrityStatus;
    }

    public void setIntegrityStatus(IntegrityStatus integrityStatus) {
        this.integrityStatus = integrityStatus;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }
}
