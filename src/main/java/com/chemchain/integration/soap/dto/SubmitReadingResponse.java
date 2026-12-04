package com.chemchain.integration.soap.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

/**
 * SOAP response returned after evaluating and persisting an integrity reading.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "SubmitReadingResult", propOrder = {"readingId", "sampleId", "integrityStatus", "message"})
public class SubmitReadingResponse {

    @XmlElement(required = true)
    private Long readingId;

    @XmlElement(required = true)
    private Long sampleId;

    @XmlElement(required = true)
    private String integrityStatus;

    @XmlElement(required = true)
    private String message;

    public SubmitReadingResponse() {
    }

    public SubmitReadingResponse(Long readingId, Long sampleId, String integrityStatus, String message) {
        this.readingId = readingId;
        this.sampleId = sampleId;
        this.integrityStatus = integrityStatus;
        this.message = message;
    }

    public Long getReadingId() {
        return readingId;
    }

    public void setReadingId(Long readingId) {
        this.readingId = readingId;
    }

    public Long getSampleId() {
        return sampleId;
    }

    public void setSampleId(Long sampleId) {
        this.sampleId = sampleId;
    }

    public String getIntegrityStatus() {
        return integrityStatus;
    }

    public void setIntegrityStatus(String integrityStatus) {
        this.integrityStatus = integrityStatus;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
