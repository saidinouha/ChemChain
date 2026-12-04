package com.chemchain.integration.xml;

import com.chemchain.integration.xml.model.CustodyEventInfo;
import com.chemchain.integration.xml.model.FacilityInfo;
import com.chemchain.integration.xml.model.IntegrityAlertInfo;
import com.chemchain.integration.xml.model.IntegrityReadingInfo;
import com.chemchain.integration.xml.model.SampleInfo;
import com.chemchain.integration.xml.model.SampleManifest;
import com.chemchain.model.ChemicalSample;
import com.chemchain.model.CustodyEvent;
import com.chemchain.model.Facility;
import com.chemchain.model.IntegrityAlert;
import com.chemchain.model.IntegrityReading;
import com.chemchain.service.AlertService;
import com.chemchain.service.CustodyService;
import com.chemchain.service.FacilityService;
import com.chemchain.service.IntegrityMonitoringService;
import com.chemchain.service.SampleService;
import com.chemchain.service.exception.ValidationException;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.Unmarshaller;
import org.w3c.dom.Document;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.transform.dom.DOMSource;
import javax.xml.validation.Schema;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Builds, marshals, unmarshals, and XSD-validates {@link SampleManifest} XML documents
 * using the existing service layer.
 */
public class SampleManifestService {

    public static final String MANIFEST_XSD_PATH = "xsd/sample-manifest.xsd";

    private final SampleService sampleService;
    private final FacilityService facilityService;
    private final CustodyService custodyService;
    private final IntegrityMonitoringService monitoringService;
    private final AlertService alertService;

    private final JAXBContext jaxbContext;
    private final Schema manifestSchema;

    public SampleManifestService(SampleService sampleService,
                                 FacilityService facilityService,
                                 CustodyService custodyService,
                                 IntegrityMonitoringService monitoringService,
                                 AlertService alertService) {
        this.sampleService = sampleService;
        this.facilityService = facilityService;
        this.custodyService = custodyService;
        this.monitoringService = monitoringService;
        this.alertService = alertService;
        this.manifestSchema = XmlSecurityHelper.loadSchema(MANIFEST_XSD_PATH);
        try {
            this.jaxbContext = JAXBContext.newInstance(SampleManifest.class);
        } catch (JAXBException ex) {
            throw new IllegalStateException("Failed to initialize JAXBContext for SampleManifest", ex);
        }
    }

    /**
     * Generates a complete {@link SampleManifest} from live service-layer data for a sample ID.
     */
    public SampleManifest generateManifest(long sampleId) {
        ChemicalSample sample = sampleService.getSampleById(sampleId);
        return buildManifest(sample);
    }

    /**
     * Generates a complete {@link SampleManifest} from live service-layer data for a sample code.
     */
    public SampleManifest generateManifestByCode(String sampleCode) {
        ChemicalSample sample = sampleService.getSampleByCode(sampleCode);
        return buildManifest(sample);
    }

    /**
     * Marshals a {@link SampleManifest} into formatted UTF-8 XML validated against {@code sample-manifest.xsd}.
     */
    public String marshalToXml(SampleManifest manifest) {
        if (manifest == null) {
            throw new ValidationException("SampleManifest must not be null");
        }
        try (StringWriter writer = new StringWriter()) {
            Marshaller marshaller = jaxbContext.createMarshaller();
            marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
            marshaller.setProperty(Marshaller.JAXB_ENCODING, "UTF-8");
            marshaller.setSchema(manifestSchema);
            marshaller.marshal(manifest, writer);
            return writer.toString();
        } catch (JAXBException | IOException ex) {
            throw new ValidationException("Failed to marshal SampleManifest to valid XML: " + extractXmlError(ex), ex);
        }
    }

    /**
     * Securely parses, validates against {@code sample-manifest.xsd}, and unmarshals XML into {@link SampleManifest}.
     */
    public SampleManifest unmarshalFromXml(String xml) {
        Document document = XmlSecurityHelper.parseSecureDocument(xml);
        validateDocument(document);
        try {
            Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
            unmarshaller.setSchema(manifestSchema);
            return (SampleManifest) unmarshaller.unmarshal(document);
        } catch (JAXBException ex) {
            throw new ValidationException("Failed to unmarshal SampleManifest XML: " + extractXmlError(ex), ex);
        }
    }

    /**
     * Securely parses and validates an XML string against {@code sample-manifest.xsd}.
     */
    public void validateXml(String xml) {
        Document document = XmlSecurityHelper.parseSecureDocument(xml);
        validateDocument(document);
    }

    private void validateDocument(Document document) {
        try {
            Validator validator = manifestSchema.newValidator();
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            validator.validate(new DOMSource(document));
        } catch (SAXParseException ex) {
            throw new ValidationException(
                    "XML schema validation failed at line " + ex.getLineNumber()
                            + ", column " + ex.getColumnNumber() + ": " + ex.getMessage(),
                    ex);
        } catch (SAXException ex) {
            throw new ValidationException("XML schema validation failed: " + ex.getMessage(), ex);
        } catch (IOException ex) {
            throw new IllegalStateException("I/O failure during XML validation", ex);
        }
    }

    private SampleManifest buildManifest(ChemicalSample sample) {
        Map<Long, Facility> facilitiesById = facilityService.getAllFacilities().stream()
                .collect(Collectors.toMap(Facility::getId, Function.identity()));

        Facility currentFacility = facilitiesById.get(sample.getCurrentFacilityId());
        if (currentFacility == null) {
            currentFacility = facilityService.getFacilityById(sample.getCurrentFacilityId());
        }

        List<CustodyEvent> events = custodyService.getCustodyHistory(sample.getId());
        List<IntegrityReading> readings = monitoringService.getReadingsForSample(sample.getId());
        List<IntegrityAlert> alerts = alertService.getAlertsBySample(sample.getId());

        SampleManifest manifest = new SampleManifest();
        manifest.setSchemaVersion(SampleManifest.SCHEMA_VERSION);
        manifest.setGeneratedAt(LocalDateTime.now().withNano(0));
        manifest.setSample(mapSample(sample));
        manifest.setCurrentFacility(mapFacility(currentFacility));
        manifest.setCustodyHistory(events.stream()
                .map(e -> mapCustodyEvent(e, facilitiesById))
                .toList());
        manifest.setIntegrityReadings(readings.stream()
                .map(r -> mapReading(r, facilitiesById))
                .toList());
        manifest.setIntegrityAlerts(alerts.stream()
                .map(this::mapAlert)
                .toList());
        return manifest;
    }

    private SampleInfo mapSample(ChemicalSample sample) {
        SampleInfo info = new SampleInfo();
        info.setId(sample.getId());
        info.setSampleCode(sample.getSampleCode());
        info.setChemicalName(sample.getChemicalName());
        info.setCasNumber(sample.getCasNumber());
        info.setBatchNumber(sample.getBatchNumber());
        info.setHazardClass(sample.getHazardClass());
        info.setQuantity(sample.getQuantity());
        info.setUnit(sample.getUnit());
        info.setMinTempC(sample.getMinTempC());
        info.setMaxTempC(sample.getMaxTempC());
        info.setMaxHumidityPct(sample.getMaxHumidityPct());
        info.setStatus(sample.getStatus());
        info.setCreatedAt(sample.getCreatedAt());
        info.setUpdatedAt(sample.getUpdatedAt());
        return info;
    }

    private FacilityInfo mapFacility(Facility facility) {
        FacilityInfo info = new FacilityInfo();
        info.setId(facility.getId());
        info.setCode(facility.getCode());
        info.setName(facility.getName());
        info.setFacilityType(facility.getFacilityType());
        info.setLocation(facility.getLocation());
        info.setContactEmail(facility.getContactEmail());
        return info;
    }

    private CustodyEventInfo mapCustodyEvent(CustodyEvent event, Map<Long, Facility> facilitiesById) {
        CustodyEventInfo info = new CustodyEventInfo();
        info.setId(event.getId());
        info.setEventTimestamp(event.getEventTimestamp());
        info.setActionType(event.getActionType());

        if (event.getFromFacilityId() != null) {
            Facility from = facilitiesById.get(event.getFromFacilityId());
            if (from != null) {
                info.setFromFacilityCode(from.getCode());
                info.setFromFacilityName(from.getName());
            }
        }
        Facility to = facilitiesById.get(event.getToFacilityId());
        if (to != null) {
            info.setToFacilityCode(to.getCode());
            info.setToFacilityName(to.getName());
        } else {
            info.setToFacilityCode("FAC-" + event.getToFacilityId());
            info.setToFacilityName("Facility #" + event.getToFacilityId());
        }

        info.setHandlerName(event.getHandlerName());
        info.setSealNumber(event.getSealNumber());
        info.setSealIntact(event.isSealIntact());
        info.setNotes(event.getNotes());
        return info;
    }

    private IntegrityReadingInfo mapReading(IntegrityReading reading, Map<Long, Facility> facilitiesById) {
        IntegrityReadingInfo info = new IntegrityReadingInfo();
        info.setId(reading.getId());
        info.setRecordedAt(reading.getRecordedAt());
        info.setSensorId(reading.getSensorId());
        if (reading.getFacilityId() != null) {
            Facility facility = facilitiesById.get(reading.getFacilityId());
            if (facility != null) {
                info.setFacilityCode(facility.getCode());
            }
        }
        info.setTemperatureC(reading.getTemperatureC());
        info.setHumidityPct(reading.getHumidityPct());
        info.setSealIntact(reading.isSealIntact());
        info.setIntegrityStatus(reading.getIntegrityStatus());
        return info;
    }

    private IntegrityAlertInfo mapAlert(IntegrityAlert alert) {
        IntegrityAlertInfo info = new IntegrityAlertInfo();
        info.setId(alert.getId());
        info.setAlertType(alert.getAlertType());
        info.setSeverity(alert.getSeverity());
        info.setMessage(alert.getMessage());
        info.setCreatedAt(alert.getCreatedAt());
        info.setResolved(alert.isResolved());
        info.setResolvedBy(alert.getResolvedBy());
        info.setResolvedAt(alert.getResolvedAt());
        return info;
    }

    private String extractXmlError(Exception ex) {
        if (ex instanceof JAXBException jaxbEx && jaxbEx.getLinkedException() != null) {
            return jaxbEx.getLinkedException().getMessage();
        }
        return ex.getMessage();
    }
}
