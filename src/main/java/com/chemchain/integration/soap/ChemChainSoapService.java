package com.chemchain.integration.soap;

import com.chemchain.integration.soap.dto.GetSampleManifestRequest;
import com.chemchain.integration.soap.dto.GetSampleManifestResponse;
import com.chemchain.integration.soap.dto.RegisterSampleRequest;
import com.chemchain.integration.soap.dto.RegisterSampleResponse;
import com.chemchain.integration.soap.dto.SubmitReadingRequest;
import com.chemchain.integration.soap.dto.SubmitReadingResponse;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;

/**
 * JAX-WS Service Endpoint Interface for external laboratory & compliance partner integration.
 */
@WebService(name = "ChemChainPort", targetNamespace = ChemChainSoapService.NAMESPACE)
public interface ChemChainSoapService {

    String NAMESPACE = "http://chemchain.com/soap/v1";

    @WebMethod(operationName = "registerExternalSample")
    @WebResult(name = "registerSampleResponse")
    RegisterSampleResponse registerExternalSample(
            @WebParam(name = "request") RegisterSampleRequest request) throws ChemChainSoapFault;

    @WebMethod(operationName = "submitIntegrityReading")
    @WebResult(name = "submitReadingResponse")
    SubmitReadingResponse submitIntegrityReading(
            @WebParam(name = "request") SubmitReadingRequest request) throws ChemChainSoapFault;

    @WebMethod(operationName = "getSampleManifest")
    @WebResult(name = "getSampleManifestResponse")
    GetSampleManifestResponse getSampleManifest(
            @WebParam(name = "request") GetSampleManifestRequest request) throws ChemChainSoapFault;
}
