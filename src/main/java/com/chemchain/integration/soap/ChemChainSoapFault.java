package com.chemchain.integration.soap;

import com.chemchain.integration.soap.dto.SoapFaultInfo;
import jakarta.xml.ws.WebFault;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Checked JAX-WS fault carrying structured error codes without exposing internal stack traces or SQL details.
 */
@WebFault(name = "ChemChainFault", targetNamespace = ChemChainSoapService.NAMESPACE)
public class ChemChainSoapFault extends Exception {

    private final SoapFaultInfo faultInfo;

    public ChemChainSoapFault(String errorCode, String message) {
        super(message);
        this.faultInfo = new SoapFaultInfo(
                errorCode,
                message,
                LocalDateTime.now().withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
    }

    public ChemChainSoapFault(String message, SoapFaultInfo faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public SoapFaultInfo getFaultInfo() {
        return faultInfo;
    }
}
