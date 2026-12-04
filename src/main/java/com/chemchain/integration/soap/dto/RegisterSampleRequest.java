package com.chemchain.integration.soap.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

import java.math.BigDecimal;

/**
 * SOAP request payload for registering an external chemical sample with initial custody.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "RegisterSampleRequest", propOrder = {
        "sampleCode",
        "chemicalName",
        "casNumber",
        "batchNumber",
        "hazardClass",
        "quantity",
        "unit",
        "minTempC",
        "maxTempC",
        "maxHumidityPct",
        "initialFacilityId",
        "handlerName",
        "sealNumber",
        "notes"
})
public class RegisterSampleRequest {

    @XmlElement(required = true)
    private String sampleCode;

    @XmlElement(required = true)
    private String chemicalName;

    @XmlElement(required = true)
    private String casNumber;

    @XmlElement(required = true)
    private String batchNumber;

    @XmlElement(required = true)
    private String hazardClass;

    @XmlElement(required = true)
    private BigDecimal quantity;

    @XmlElement(required = true)
    private String unit;

    @XmlElement(required = true)
    private BigDecimal minTempC;

    @XmlElement(required = true)
    private BigDecimal maxTempC;

    @XmlElement(required = true)
    private BigDecimal maxHumidityPct;

    @XmlElement(required = true)
    private Long initialFacilityId;

    @XmlElement(required = true)
    private String handlerName;

    @XmlElement(required = true)
    private String sealNumber;

    private String notes;

    public RegisterSampleRequest() {
    }

    public String getSampleCode() {
        return sampleCode;
    }

    public void setSampleCode(String sampleCode) {
        this.sampleCode = sampleCode;
    }

    public String getChemicalName() {
        return chemicalName;
    }

    public void setChemicalName(String chemicalName) {
        this.chemicalName = chemicalName;
    }

    public String getCasNumber() {
        return casNumber;
    }

    public void setCasNumber(String casNumber) {
        this.casNumber = casNumber;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public void setBatchNumber(String batchNumber) {
        this.batchNumber = batchNumber;
    }

    public String getHazardClass() {
        return hazardClass;
    }

    public void setHazardClass(String hazardClass) {
        this.hazardClass = hazardClass;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getMinTempC() {
        return minTempC;
    }

    public void setMinTempC(BigDecimal minTempC) {
        this.minTempC = minTempC;
    }

    public BigDecimal getMaxTempC() {
        return maxTempC;
    }

    public void setMaxTempC(BigDecimal maxTempC) {
        this.maxTempC = maxTempC;
    }

    public BigDecimal getMaxHumidityPct() {
        return maxHumidityPct;
    }

    public void setMaxHumidityPct(BigDecimal maxHumidityPct) {
        this.maxHumidityPct = maxHumidityPct;
    }

    public Long getInitialFacilityId() {
        return initialFacilityId;
    }

    public void setInitialFacilityId(Long initialFacilityId) {
        this.initialFacilityId = initialFacilityId;
    }

    public String getHandlerName() {
        return handlerName;
    }

    public void setHandlerName(String handlerName) {
        this.handlerName = handlerName;
    }

    public String getSealNumber() {
        return sealNumber;
    }

    public void setSealNumber(String sealNumber) {
        this.sealNumber = sealNumber;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
