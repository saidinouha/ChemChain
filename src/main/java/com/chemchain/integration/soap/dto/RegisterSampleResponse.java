package com.chemchain.integration.soap.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

/**
 * SOAP response returned after registering an external chemical sample.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "RegisterSampleResult", propOrder = {"sampleId", "sampleCode", "status", "message"})
public class RegisterSampleResponse {

    @XmlElement(required = true)
    private Long sampleId;

    @XmlElement(required = true)
    private String sampleCode;

    @XmlElement(required = true)
    private String status;

    @XmlElement(required = true)
    private String message;

    public RegisterSampleResponse() {
    }

    public RegisterSampleResponse(Long sampleId, String sampleCode, String status, String message) {
        this.sampleId = sampleId;
        this.sampleCode = sampleCode;
        this.status = status;
        this.message = message;
    }

    public Long getSampleId() {
        return sampleId;
    }

    public void setSampleId(Long sampleId) {
        this.sampleId = sampleId;
    }

    public String getSampleCode() {
        return sampleCode;
    }

    public void setSampleCode(String sampleCode) {
        this.sampleCode = sampleCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
