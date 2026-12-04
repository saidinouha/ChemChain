package com.chemchain.integration.soap.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

import java.math.BigDecimal;

/**
 * SOAP request payload for submitting an integrity reading from an external facility.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "SubmitReadingRequest", propOrder = {
        "sampleId",
        "facilityId",
        "sensorId",
        "temperatureC",
        "humidityPct",
        "sealIntact"
})
public class SubmitReadingRequest {

    @XmlElement(required = true)
    private Long sampleId;

    private Long facilityId;

    @XmlElement(required = true)
    private String sensorId;

    @XmlElement(required = true)
    private BigDecimal temperatureC;

    @XmlElement(required = true)
    private BigDecimal humidityPct;

    @XmlElement(required = true)
    private Boolean sealIntact;

    public SubmitReadingRequest() {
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

    public Boolean getSealIntact() {
        return sealIntact;
    }

    public void setSealIntact(Boolean sealIntact) {
        this.sealIntact = sealIntact;
    }
}
