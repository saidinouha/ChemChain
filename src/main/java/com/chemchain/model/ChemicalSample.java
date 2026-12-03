package com.chemchain.model;

import com.chemchain.model.enums.HazardClass;
import com.chemchain.model.enums.SampleStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a tracked chemical sample along with its environmental integrity thresholds and current location.
 */
public class ChemicalSample {

    private Long id;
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
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ChemicalSample() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChemicalSample that)) return false;
        return Objects.equals(id, that.id) && Objects.equals(sampleCode, that.sampleCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, sampleCode);
    }

    @Override
    public String toString() {
        return "ChemicalSample{id=" + id + ", sampleCode='" + sampleCode + "', chemicalName='" + chemicalName
                + "', status=" + status + ", currentFacilityId=" + currentFacilityId + "}";
    }
}
