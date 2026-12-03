package com.chemchain.model;

import com.chemchain.model.enums.CustodyAction;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Immutable audit record representing a custody handover, inspection, or lifecycle action on a sample.
 */
public class CustodyEvent {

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

    public CustodyEvent() {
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CustodyEvent that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "CustodyEvent{id=" + id + ", sampleId=" + sampleId + ", actionType=" + actionType
                + ", fromFacilityId=" + fromFacilityId + ", toFacilityId=" + toFacilityId
                + ", sealIntact=" + sealIntact + "}";
    }
}
