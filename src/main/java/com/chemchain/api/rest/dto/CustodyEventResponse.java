package com.chemchain.api.rest.dto;

import com.chemchain.model.enums.CustodyAction;

import java.time.LocalDateTime;

/**
 * Response payload representing a custody event in a sample's history.
 */
public class CustodyEventResponse {

    private Long id;
    private Long sampleId;
    private Long fromFacilityId;
    private Long toFacilityId;
    private String handlerName;
    private CustodyAction actionType;
    private String sealNumber;
    private boolean sealIntact;
    private String notes;
    private LocalDateTime eventTimestamp;

    public CustodyEventResponse() {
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

    public Long getFromFacilityId() {
        return fromFacilityId;
    }

    public void setFromFacilityId(Long fromFacilityId) {
        this.fromFacilityId = fromFacilityId;
    }

    public Long getToFacilityId() {
        return toFacilityId;
    }

    public void setToFacilityId(Long toFacilityId) {
        this.toFacilityId = toFacilityId;
    }

    public String getHandlerName() {
        return handlerName;
    }

    public void setHandlerName(String handlerName) {
        this.handlerName = handlerName;
    }

    public CustodyAction getActionType() {
        return actionType;
    }

    public void setActionType(CustodyAction actionType) {
        this.actionType = actionType;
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

    public LocalDateTime getEventTimestamp() {
        return eventTimestamp;
    }

    public void setEventTimestamp(LocalDateTime eventTimestamp) {
        this.eventTimestamp = eventTimestamp;
    }
}
