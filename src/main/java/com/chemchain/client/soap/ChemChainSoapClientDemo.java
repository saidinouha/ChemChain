package com.chemchain.client.soap;

import com.chemchain.integration.soap.client.ChemChainPort;
import com.chemchain.integration.soap.client.ChemChainService;
import com.chemchain.integration.soap.client.ChemChainSoapFault;
import com.chemchain.integration.soap.client.GetSampleManifestRequest;
import com.chemchain.integration.soap.client.RegisterSampleRequest;
import com.chemchain.integration.soap.client.RegisterSampleResult;
import com.chemchain.integration.soap.client.SampleManifestResult;
import com.chemchain.integration.soap.client.SoapFaultInfo;
import com.chemchain.integration.soap.client.SubmitReadingRequest;
import com.chemchain.integration.soap.client.SubmitReadingResult;

import java.math.BigDecimal;
import java.net.URL;

/**
 * Runnable Java SOAP client demonstrating calls through the wsimport-generated WSDL proxy.
 */
public class ChemChainSoapClientDemo {

    private static final String DEFAULT_WSDL_URL = "http://localhost:8081/soap/ChemChainService?wsdl";

    public static void main(String[] args) throws Exception {
        String wsdlUrl = args.length > 0 ? args[0] : DEFAULT_WSDL_URL;
        ChemChainService service = new ChemChainService(new URL(wsdlUrl));
        ChemChainPort port = service.getChemChainPort();

        String sampleCode = "CHM-SOAP-" + (System.currentTimeMillis() % 100000);

        // 1. Register an external sample
        RegisterSampleRequest regReq = new RegisterSampleRequest();
        regReq.setSampleCode(sampleCode);
        regReq.setChemicalName("Isopropanol 99.9%");
        regReq.setCasNumber("67-63-0");
        regReq.setBatchNumber("BATCH-SOAP-01");
        regReq.setHazardClass("FLAMMABLE");
        regReq.setQuantity(new BigDecimal("250.00"));
        regReq.setUnit("mL");
        regReq.setMinTempC(new BigDecimal("10.00"));
        regReq.setMaxTempC(new BigDecimal("25.00"));
        regReq.setMaxHumidityPct(new BigDecimal("50.00"));
        regReq.setInitialFacilityId(1L);
        regReq.setHandlerName("External Partner Lab");
        regReq.setSealNumber("SEAL-SOAP-1");
        regReq.setNotes("Submitted via generated JAX-WS client");

        RegisterSampleResult regRes = port.registerExternalSample(regReq);
        System.out.println("Registered sample: id=" + regRes.getSampleId()
                + ", code=" + regRes.getSampleCode() + ", status=" + regRes.getStatus());

        // 2. Submit an integrity reading
        SubmitReadingRequest readingReq = new SubmitReadingRequest();
        readingReq.setSampleId(regRes.getSampleId());
        readingReq.setSensorId("SOAP-SENSOR-01");
        readingReq.setTemperatureC(new BigDecimal("18.50"));
        readingReq.setHumidityPct(new BigDecimal("42.00"));
        readingReq.setSealIntact(true);

        SubmitReadingResult readingRes = port.submitIntegrityReading(readingReq);
        System.out.println("Submitted reading: id=" + readingRes.getReadingId()
                + ", status=" + readingRes.getIntegrityStatus()
                + ", message=" + readingRes.getMessage());

        // 3. Retrieve complete XML manifest
        GetSampleManifestRequest manifestReq = new GetSampleManifestRequest();
        manifestReq.setSampleCode(sampleCode);
        SampleManifestResult manifestRes = port.getSampleManifest(manifestReq);
        System.out.println("Retrieved manifest for " + manifestRes.getSampleCode()
                + " (schemaVersion=" + manifestRes.getSchemaVersion()
                + ", xmlLength=" + manifestRes.getManifestXml().length() + ")");

        // 4. Demonstrate structured SOAP Fault handling
        try {
            GetSampleManifestRequest missingReq = new GetSampleManifestRequest();
            missingReq.setSampleId(999999L);
            port.getSampleManifest(missingReq);
        } catch (ChemChainSoapFault fault) {
            SoapFaultInfo info = fault.getFaultInfo();
            System.out.println("Handled SOAP fault: code=" + info.getErrorCode()
                    + ", message=" + info.getMessage());
        }
    }
}
