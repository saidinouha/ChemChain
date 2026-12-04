package com.chemchain.api.rest.dto;

import com.chemchain.model.enums.HazardClass;
import com.chemchain.model.enums.SampleStatus;

import java.math.BigDecimal;

/**
 * Request payload for creating, registering, or updating a chemical sample.
 */
public class SampleRequest {

    private String sampleCode;
    private String chemicalName;
    private String casNumber;
    private String batchNumber;
    private HazardClass hazardClass;
    private BigDecimal quantity;
    private String unit;
    private BigDecimal minTempC;
    private BigDecimal maxTempC;
    private BigDecimal maxHumidityPct;
    private Long currentFacilityId;
    private SampleStatus status;

    // Optional fields used when registering initial custody atomically on POST /api/samples
    private String handlerName;
    private String sealNumber;
    private String notes;

    public SampleRequest() {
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

    public HazardClass getHazardClass() {
        return hazardClass;
    }

    public void setHazardClass(HazardClass hazardClass) {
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

    public Long getCurrentFacilityId() {
        return currentFacilityId;
    }

    public void setCurrentFacilityId(Long currentFacilityId) {
        this.currentFacilityId = currentFacilityId;
    }

    public SampleStatus getStatus() {
        return status;
    }

    public void setStatus(SampleStatus status) {
        this.status = status;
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
