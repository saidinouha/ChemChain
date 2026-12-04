package com.chemchain.integration.soap.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/**
 * SOAP request payload for retrieving a sample's XML traceability manifest by ID or sample code.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "GetSampleManifestRequest", propOrder = {"sampleId", "sampleCode"})
public class GetSampleManifestRequest {

    private Long sampleId;
    private String sampleCode;

    public GetSampleManifestRequest() {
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
}
