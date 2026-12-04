package com.chemchain.integration.soap.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

/**
 * SOAP response carrying the Stage 5 XSD-validated SampleManifest XML document.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "SampleManifestResult", propOrder = {"sampleCode", "schemaVersion", "manifestXml"})
public class GetSampleManifestResponse {

    @XmlElement(required = true)
    private String sampleCode;

    @XmlElement(required = true)
    private String schemaVersion;

    @XmlElement(required = true)
    private String manifestXml;

    public GetSampleManifestResponse() {
    }

    public GetSampleManifestResponse(String sampleCode, String schemaVersion, String manifestXml) {
        this.sampleCode = sampleCode;
        this.schemaVersion = schemaVersion;
        this.manifestXml = manifestXml;
    }

    public String getSampleCode() {
        return sampleCode;
    }

    public void setSampleCode(String sampleCode) {
        this.sampleCode = sampleCode;
    }

    public String getSchemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(String schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    public String getManifestXml() {
        return manifestXml;
    }

    public void setManifestXml(String manifestXml) {
        this.manifestXml = manifestXml;
    }
}
