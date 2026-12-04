package com.chemchain.integration.xml.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Root JAXB representation of a chemical sample's complete traceability and integrity manifest.
 */
@XmlRootElement(name = "SampleManifest")
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(propOrder = {
        "generatedAt",
        "sample",
        "currentFacility",
        "custodyHistory",
        "integrityReadings",
        "integrityAlerts"
})
public class SampleManifest {

    public static final String SCHEMA_VERSION = "1.0";
    public static final String NAMESPACE = "http://chemchain.com/xml/manifest/v1";

    @XmlAttribute(name = "schemaVersion", required = true)
    private String schemaVersion = SCHEMA_VERSION;

    @XmlElement(required = true)
    private LocalDateTime generatedAt;

    @XmlElement(required = true)
    private SampleInfo sample;

    @XmlElement(required = true)
    private FacilityInfo currentFacility;

    @XmlElementWrapper(name = "custodyHistory", required = true)
    @XmlElement(name = "custodyEvent")
    private List<CustodyEventInfo> custodyHistory = new ArrayList<>();

    @XmlElementWrapper(name = "integrityReadings", required = true)
    @XmlElement(name = "reading")
    private List<IntegrityReadingInfo> integrityReadings = new ArrayList<>();

    @XmlElementWrapper(name = "integrityAlerts", required = true)
    @XmlElement(name = "alert")
    private List<IntegrityAlertInfo> integrityAlerts = new ArrayList<>();

    public SampleManifest() {
    }

    public String getSchemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(String schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public SampleInfo getSample() {
        return sample;
    }

    public void setSample(SampleInfo sample) {
        this.sample = sample;
    }

    public FacilityInfo getCurrentFacility() {
        return currentFacility;
    }

    public void setCurrentFacility(FacilityInfo currentFacility) {
        this.currentFacility = currentFacility;
    }

    public List<CustodyEventInfo> getCustodyHistory() {
        return custodyHistory;
    }

    public void setCustodyHistory(List<CustodyEventInfo> custodyHistory) {
        this.custodyHistory = custodyHistory != null ? custodyHistory : new ArrayList<>();
    }

    public List<IntegrityReadingInfo> getIntegrityReadings() {
        return integrityReadings;
    }

    public void setIntegrityReadings(List<IntegrityReadingInfo> integrityReadings) {
        this.integrityReadings = integrityReadings != null ? integrityReadings : new ArrayList<>();
    }

    public List<IntegrityAlertInfo> getIntegrityAlerts() {
        return integrityAlerts;
    }

    public void setIntegrityAlerts(List<IntegrityAlertInfo> integrityAlerts) {
        this.integrityAlerts = integrityAlerts != null ? integrityAlerts : new ArrayList<>();
    }
}
