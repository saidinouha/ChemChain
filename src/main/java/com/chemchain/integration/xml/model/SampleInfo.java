package com.chemchain.integration.xml.model;

import com.chemchain.model.enums.HazardClass;
import com.chemchain.model.enums.SampleStatus;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * JAXB representation of core chemical sample attributes and environmental limits.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(propOrder = {
        "id",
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
        "status",
        "createdAt",
        "updatedAt"
})
public class SampleInfo {

    private Long id;

    @XmlElement(required = true)
    private String sampleCode;

    @XmlElement(required = true)
    private String chemicalName;

    @XmlElement(required = true)
    private String casNumber;

    @XmlElement(required = true)
    private String batchNumber;

    @XmlElement(required = true)
    private HazardClass hazardClass;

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
    private SampleStatus status;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public SampleInfo() {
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
}
