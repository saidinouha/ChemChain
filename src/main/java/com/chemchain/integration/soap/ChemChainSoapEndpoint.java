package com.chemchain.integration.soap;

import com.chemchain.integration.soap.dto.GetSampleManifestRequest;
import com.chemchain.integration.soap.dto.GetSampleManifestResponse;
import com.chemchain.integration.soap.dto.RegisterSampleRequest;
import com.chemchain.integration.soap.dto.RegisterSampleResponse;
import com.chemchain.integration.soap.dto.SubmitReadingRequest;
import com.chemchain.integration.soap.dto.SubmitReadingResponse;
import com.chemchain.integration.xml.SampleManifestService;
import com.chemchain.integration.xml.model.SampleManifest;
import com.chemchain.model.ChemicalSample;
import com.chemchain.model.IntegrityReading;
import com.chemchain.model.enums.HazardClass;
import com.chemchain.service.IntegrityMonitoringService;
import com.chemchain.service.SampleService;
import com.chemchain.service.exception.ConflictException;
import com.chemchain.service.exception.NotFoundException;
import com.chemchain.service.exception.ValidationException;
import jakarta.jws.WebService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

/**
 * JAX-WS SOAP endpoint implementation delegating all business logic to Stage 3B and Stage 5 services.
 */
@WebService(
        serviceName = "ChemChainService",
        portName = "ChemChainPort",
        targetNamespace = ChemChainSoapService.NAMESPACE,
        endpointInterface = "com.chemchain.integration.soap.ChemChainSoapService"
)
public class ChemChainSoapEndpoint implements ChemChainSoapService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ChemChainSoapEndpoint.class);

    private final SampleService sampleService;
    private final IntegrityMonitoringService monitoringService;
    private final SampleManifestService manifestService;

    public ChemChainSoapEndpoint(SampleService sampleService,
                                 IntegrityMonitoringService monitoringService,
                                 SampleManifestService manifestService) {
        this.sampleService = sampleService;
        this.monitoringService = monitoringService;
        this.manifestService = manifestService;
    }

    @Override
    public RegisterSampleResponse registerExternalSample(RegisterSampleRequest request) throws ChemChainSoapFault {
        try {
            if (request == null) {
                throw new ValidationException("RegisterSampleRequest must not be null");
            }

            ChemicalSample sample = new ChemicalSample();
            sample.setSampleCode(request.getSampleCode());
            sample.setChemicalName(request.getChemicalName());
            sample.setCasNumber(request.getCasNumber());
            sample.setBatchNumber(request.getBatchNumber());
            sample.setHazardClass(parseHazardClass(request.getHazardClass()));
            sample.setQuantity(request.getQuantity());
            sample.setUnit(request.getUnit());
            sample.setMinTempC(request.getMinTempC());
            sample.setMaxTempC(request.getMaxTempC());
            sample.setMaxHumidityPct(request.getMaxHumidityPct());
            sample.setCurrentFacilityId(request.getInitialFacilityId());

            ChemicalSample registered = sampleService.registerSample(
                    sample,
                    request.getHandlerName(),
                    request.getSealNumber(),
                    request.getNotes());

            return new RegisterSampleResponse(
                    registered.getId(),
                    registered.getSampleCode(),
                    registered.getStatus().name(),
                    "External sample registered successfully with initial custody event.");
        } catch (RuntimeException ex) {
            throw mapException(ex);
        }
    }

    @Override
    public SubmitReadingResponse submitIntegrityReading(SubmitReadingRequest request) throws ChemChainSoapFault {
        try {
            if (request == null) {
                throw new ValidationException("SubmitReadingRequest must not be null");
            }
            if (request.getSealIntact() == null) {
                throw new ValidationException("sealIntact is required");
            }

            IntegrityReading reading = new IntegrityReading();
            reading.setSampleId(request.getSampleId());
            reading.setFacilityId(request.getFacilityId());
            reading.setSensorId(request.getSensorId());
            reading.setTemperatureC(request.getTemperatureC());
            reading.setHumidityPct(request.getHumidityPct());
            reading.setSealIntact(request.getSealIntact());

            IntegrityReading saved = monitoringService.recordReading(reading);
            String message = switch (saved.getIntegrityStatus()) {
                case OK -> "Integrity reading recorded within acceptable thresholds.";
                case WARNING -> "Integrity reading recorded with warning status.";
                case BREACH -> "Integrity breach detected; compliance alert(s) triggered and sample flagged.";
            };

            return new SubmitReadingResponse(
                    saved.getId(),
                    saved.getSampleId(),
                    saved.getIntegrityStatus().name(),
                    message);
        } catch (RuntimeException ex) {
            throw mapException(ex);
        }
    }

    @Override
    public GetSampleManifestResponse getSampleManifest(GetSampleManifestRequest request) throws ChemChainSoapFault {
        try {
            if (request == null) {
                throw new ValidationException("GetSampleManifestRequest must not be null");
            }
            boolean hasId = request.getSampleId() != null;
            boolean hasCode = request.getSampleCode() != null && !request.getSampleCode().isBlank();
            if (!hasId && !hasCode) {
                throw new ValidationException("Either sampleId or sampleCode must be provided");
            }

            SampleManifest manifest = hasId
                    ? manifestService.generateManifest(request.getSampleId())
                    : manifestService.generateManifestByCode(request.getSampleCode());
            String xml = manifestService.marshalToXml(manifest);

            return new GetSampleManifestResponse(
                    manifest.getSample().getSampleCode(),
                    manifest.getSchemaVersion(),
                    xml);
        } catch (RuntimeException ex) {
            throw mapException(ex);
        }
    }

    private HazardClass parseHazardClass(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Hazard class is required");
        }
        try {
            return HazardClass.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(
                    "Invalid hazardClass '" + raw + "'. Allowed values: " + Arrays.toString(HazardClass.values()));
        }
    }

    private ChemChainSoapFault mapException(RuntimeException ex) {
        if (ex instanceof ValidationException) {
            return new ChemChainSoapFault("VALIDATION_ERROR", ex.getMessage());
        }
        if (ex instanceof NotFoundException) {
            return new ChemChainSoapFault("NOT_FOUND", ex.getMessage());
        }
        if (ex instanceof ConflictException) {
            return new ChemChainSoapFault("CONFLICT", ex.getMessage());
        }
        LOGGER.error("Unexpected error in ChemChain SOAP endpoint", ex);
        return new ChemChainSoapFault("INTERNAL_ERROR", "An unexpected internal server error occurred.");
    }
}
