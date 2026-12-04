package com.chemchain.integration.soap.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

/**
 * Structured SOAP fault payload returned on validation, not-found, conflict, or internal errors.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "SoapFaultInfo", propOrder = {"errorCode", "message", "timestamp"})
public class SoapFaultInfo {

    @XmlElement(required = true)
    private String errorCode;

    @XmlElement(required = true)
    private String message;

    @XmlElement(required = true)
    private String timestamp;

    public SoapFaultInfo() {
    }

    public SoapFaultInfo(String errorCode, String message, String timestamp) {
        this.errorCode = errorCode;
        this.message = message;
        this.timestamp = timestamp;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}
