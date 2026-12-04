package com.chemchain.integration.xml.model;

import com.chemchain.model.enums.CustodyAction;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

import java.time.LocalDateTime;

/**
 * JAXB representation of a single chain-of-custody event in a sample manifest.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(propOrder = {
        "id",
        "eventTimestamp",
        "actionType",
        "fromFacilityCode",
        "fromFacilityName",
        "toFacilityCode",
        "toFacilityName",
        "handlerName",
        "sealNumber",
        "sealIntact",
        "notes"
})
public class CustodyEventInfo {

    private Long id;

    @XmlElement(required = true)
    private LocalDateTime eventTimestamp;

    @XmlElement(required = true)
    private CustodyAction actionType;

    private String fromFacilityCode;
    private String fromFacilityName;

    @XmlElement(required = true)
    private String toFacilityCode;

    @XmlElement(required = true)
    private String toFacilityName;

    @XmlElement(required = true)
    private String handlerName;

    @XmlElement(required = true)
    private String sealNumber;

    private boolean sealIntact;
    private String notes;

    public CustodyEventInfo() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getEventTimestamp() {
        return eventTimestamp;
    }

    public void setEventTimestamp(LocalDateTime eventTimestamp) {
        this.eventTimestamp = eventTimestamp;
    }

    public CustodyAction getActionType() {
        return actionType;
    }

    public void setActionType(CustodyAction actionType) {
        this.actionType = actionType;
    }

    public String getFromFacilityCode() {
        return fromFacilityCode;
    }

    public void setFromFacilityCode(String fromFacilityCode) {
        this.fromFacilityCode = fromFacilityCode;
    }

    public String getFromFacilityName() {
        return fromFacilityName;
    }

    public void setFromFacilityName(String fromFacilityName) {
        this.fromFacilityName = fromFacilityName;
    }

    public String getToFacilityCode() {
        return toFacilityCode;
    }

    public void setToFacilityCode(String toFacilityCode) {
        this.toFacilityCode = toFacilityCode;
    }

    public String getToFacilityName() {
        return toFacilityName;
    }

    public void setToFacilityName(String toFacilityName) {
        this.toFacilityName = toFacilityName;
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

    public boolean isSealIntact() {
        return sealIntact;
    }

    public void setSealIntact(boolean sealIntact) {
        this.sealIntact = sealIntact;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
