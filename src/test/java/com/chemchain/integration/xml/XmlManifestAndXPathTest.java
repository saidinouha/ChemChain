package com.chemchain.integration.xml;

import com.chemchain.integration.xml.model.CustodyEventInfo;
import com.chemchain.integration.xml.model.FacilityInfo;
import com.chemchain.integration.xml.model.IntegrityAlertInfo;
import com.chemchain.integration.xml.model.IntegrityReadingInfo;
import com.chemchain.integration.xml.model.SampleInfo;
import com.chemchain.integration.xml.model.SampleManifest;
import com.chemchain.integration.xml.xpath.ManifestXPathService;
import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;
import com.chemchain.model.enums.CustodyAction;
import com.chemchain.model.enums.FacilityType;
import com.chemchain.model.enums.HazardClass;
import com.chemchain.model.enums.IntegrityStatus;
import com.chemchain.model.enums.SampleStatus;
import com.chemchain.service.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XmlManifestAndXPathTest {

    private SampleManifestService manifestService;
    private ManifestXPathService xPathService;

    @BeforeEach
    void setUp() {
        manifestService = new SampleManifestService(null, null, null, null, null);
        xPathService = new ManifestXPathService();
    }

    @Test
    void marshalsManifestToValidXmlAndUnmarshalsBack() {
        SampleManifest source = buildSampleManifest();

        String xml = manifestService.marshalToXml(source);
        assertTrue(xml.contains("http://chemchain.com/xml/manifest/v1"));
        assertTrue(xml.contains("schemaVersion=\"1.0\""));
        assertTrue(xml.contains("CHM-2026-0099"));

        manifestService.validateXml(xml);

        SampleManifest roundTrip = manifestService.unmarshalFromXml(xml);
        assertNotNull(roundTrip);
        assertEquals("1.0", roundTrip.getSchemaVersion());
        assertEquals("CHM-2026-0099", roundTrip.getSample().getSampleCode());
        assertEquals("Lyon Cryogenic Storage Vault", roundTrip.getCurrentFacility().getName());
        assertEquals(2, roundTrip.getCustodyHistory().size());
        assertEquals(2, roundTrip.getIntegrityReadings().size());
        assertEquals(1, roundTrip.getIntegrityAlerts().size());
    }

    @Test
    void validatesValidExampleXmlAndRejectsInvalidExampleXml() throws IOException {
        String validXml = loadResource("xml/examples/sample-manifest-valid.xml");
        manifestService.validateXml(validXml);

        SampleManifest parsed = manifestService.unmarshalFromXml(validXml);
        assertEquals("CHM-2026-0003", parsed.getSample().getSampleCode());
        assertEquals(2, parsed.getCustodyHistory().size());
        assertEquals(2, parsed.getIntegrityReadings().size());
        assertEquals(2, parsed.getIntegrityAlerts().size());

        String invalidXml = loadResource("xml/examples/sample-manifest-invalid.xml");
        ValidationException ex = assertThrows(ValidationException.class,
                () -> manifestService.validateXml(invalidXml));
        assertTrue(ex.getMessage().contains("line"), "Expected line/column details in validation error");
    }

    @Test
    void xPathQueriesExtractExpectedDataFromValidManifestXml() throws IOException {
        String validXml = loadResource("xml/examples/sample-manifest-valid.xml");

        assertEquals("CHM-2026-0003", xPathService.findSampleCode(validXml));
        assertEquals("Hydrogen Peroxide 30%", xPathService.findChemicalName(validXml));
        assertEquals("Central Analytical Testing Lab", xPathService.findCurrentFacilityName(validXml));
        assertEquals(2, xPathService.countCustodyEvents(validXml));

        List<String> dates = xPathService.findCustodyEventDates(validXml);
        assertEquals(2, dates.size());
        assertEquals("2026-11-30T10:00:00", dates.get(0));

        List<String> allSensors = xPathService.findAllIntegrityReadingSensors(validXml);
        assertEquals(List.of("SIM-LAB-T02", "SIM-LAB-T07"), allSensors);

        List<String> breachSensors = xPathService.findBreachReadingSensors(validXml);
        assertEquals(List.of("SIM-LAB-T07"), breachSensors);

        List<String> unresolvedAlerts = xPathService.findUnresolvedAlertMessages(validXml);
        assertEquals(2, unresolvedAlerts.size());

        List<String> criticalAlerts = xPathService.findAlertMessagesBySeverity(validXml, AlertSeverity.CRITICAL);
        assertEquals(1, criticalAlerts.size());
        assertTrue(criticalAlerts.get(0).contains("SEAL-9003"));
    }

    @Test
    void blocksXxeAndExternalDoctypeDeclarations() {
        String xxePayload = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE SampleManifest [
                    <!ENTITY xxe SYSTEM "file:///etc/passwd">
                ]>
                <SampleManifest xmlns="http://chemchain.com/xml/manifest/v1" schemaVersion="1.0">
                    <generatedAt>2026-12-04T02:00:00</generatedAt>
                    <sample>
                        <sampleCode>&xxe;</sampleCode>
                    </sample>
                </SampleManifest>
                """;

        ValidationException validateEx = assertThrows(ValidationException.class,
                () -> manifestService.validateXml(xxePayload));
        assertFalse(validateEx.getMessage().isBlank());

        assertThrows(ValidationException.class, () -> manifestService.unmarshalFromXml(xxePayload));
        assertThrows(ValidationException.class, () -> xPathService.findSampleCode(xxePayload));
    }

    private SampleManifest buildSampleManifest() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 4, 2, 0);

        SampleInfo sample = new SampleInfo();
        sample.setId(99L);
        sample.setSampleCode("CHM-2026-0099");
        sample.setChemicalName("Acetone Analytical Grade");
        sample.setCasNumber("67-64-1");
        sample.setBatchNumber("BATCH-99");
        sample.setHazardClass(HazardClass.FLAMMABLE);
        sample.setQuantity(new BigDecimal("500.00"));
        sample.setUnit("mL");
        sample.setMinTempC(new BigDecimal("15.00"));
        sample.setMaxTempC(new BigDecimal("25.00"));
        sample.setMaxHumidityPct(new BigDecimal("50.00"));
        sample.setStatus(SampleStatus.COMPROMISED);
        sample.setCreatedAt(now.minusDays(1));
        sample.setUpdatedAt(now);

        FacilityInfo facility = new FacilityInfo();
        facility.setId(2L);
        facility.setCode("FAC-STR-01");
        facility.setName("Lyon Cryogenic Storage Vault");
        facility.setFacilityType(FacilityType.STORAGE_VAULT);
        facility.setLocation("Lyon, France");
        facility.setContactEmail("storage@chemchain.local");

        CustodyEventInfo e1 = new CustodyEventInfo();
        e1.setId(1L);
        e1.setEventTimestamp(now.minusHours(5));
        e1.setActionType(CustodyAction.REGISTERED);
        e1.setToFacilityCode("FAC-SYN-01");
        e1.setToFacilityName("Paris Synthesis Laboratory");
        e1.setHandlerName("Dr. Alice Moreau");
        e1.setSealNumber("SEAL-99");
        e1.setSealIntact(true);

        CustodyEventInfo e2 = new CustodyEventInfo();
        e2.setId(2L);
        e2.setEventTimestamp(now.minusHours(2));
        e2.setActionType(CustodyAction.TRANSFERRED);
        e2.setFromFacilityCode("FAC-SYN-01");
        e2.setFromFacilityName("Paris Synthesis Laboratory");
        e2.setToFacilityCode("FAC-STR-01");
        e2.setToFacilityName("Lyon Cryogenic Storage Vault");
        e2.setHandlerName("Marc Lefevre");
        e2.setSealNumber("SEAL-99");
        e2.setSealIntact(true);

        IntegrityReadingInfo r1 = new IntegrityReadingInfo();
        r1.setId(1L);
        r1.setRecordedAt(now.minusHours(1));
        r1.setSensorId("SIM-01");
        r1.setFacilityCode("FAC-STR-01");
        r1.setTemperatureC(new BigDecimal("20.00"));
        r1.setHumidityPct(new BigDecimal("40.00"));
        r1.setSealIntact(true);
        r1.setIntegrityStatus(IntegrityStatus.OK);

        IntegrityReadingInfo r2 = new IntegrityReadingInfo();
        r2.setId(2L);
        r2.setRecordedAt(now);
        r2.setSensorId("SIM-02");
        r2.setFacilityCode("FAC-STR-01");
        r2.setTemperatureC(new BigDecimal("31.00"));
        r2.setHumidityPct(new BigDecimal("45.00"));
        r2.setSealIntact(true);
        r2.setIntegrityStatus(IntegrityStatus.BREACH);

        IntegrityAlertInfo a1 = new IntegrityAlertInfo();
        a1.setId(1L);
        a1.setAlertType(AlertType.TEMPERATURE_EXCURSION);
        a1.setSeverity(AlertSeverity.HIGH);
        a1.setMessage("Temperature 31.00 C exceeded 25.00 C");
        a1.setCreatedAt(now);
        a1.setResolved(false);

        SampleManifest manifest = new SampleManifest();
        manifest.setSchemaVersion(SampleManifest.SCHEMA_VERSION);
        manifest.setGeneratedAt(now);
        manifest.setSample(sample);
        manifest.setCurrentFacility(facility);
        manifest.setCustodyHistory(List.of(e1, e2));
        manifest.setIntegrityReadings(List.of(r1, r2));
        manifest.setIntegrityAlerts(List.of(a1));
        return manifest;
    }

    private String loadResource(String path) throws IOException {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "Missing test resource: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
