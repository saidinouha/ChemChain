package com.chemchain.api.rest.dto;

import com.chemchain.model.enums.CustodyAction;

/**
 * Request payload for transferring a sample between facilities.
 */
public class TransferRequest {

    private Long sampleId;
    private Long toFacilityId;
    private String handlerName;
    private CustodyAction actionType;
    private String sealNumber;
    private Boolean sealIntact;
    private String notes;

    public TransferRequest() {
    }

    public Long getSampleId() {
        return sampleId;
    }

    public void setSampleId(Long sampleId) {
        this.sampleId = sampleId;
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

    public Boolean getSealIntact() {
        return sealIntact;
    }

    public void setSealIntact(Boolean sealIntact) {
        this.sealIntact = sealIntact;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
