package com.chemchain.integration.xml.model;

import com.chemchain.model.enums.IntegrityStatus;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * JAXB representation of an environmental and seal integrity reading in a sample manifest.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(propOrder = {
        "id",
        "recordedAt",
        "sensorId",
        "facilityCode",
        "temperatureC",
        "humidityPct",
        "sealIntact",
        "integrityStatus"
})
public class IntegrityReadingInfo {

    private Long id;

    @XmlElement(required = true)
    private LocalDateTime recordedAt;

    @XmlElement(required = true)
    private String sensorId;

    private String facilityCode;

    @XmlElement(required = true)
    private BigDecimal temperatureC;

    @XmlElement(required = true)
    private BigDecimal humidityPct;

    private boolean sealIntact;

    @XmlElement(required = true)
    private IntegrityStatus integrityStatus;

    public IntegrityReadingInfo() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }

    public String getSensorId() {
        return sensorId;
    }

    public void setSensorId(String sensorId) {
        this.sensorId = sensorId;
    }

    public String getFacilityCode() {
        return facilityCode;
    }

    public void setFacilityCode(String facilityCode) {
        this.facilityCode = facilityCode;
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
}
