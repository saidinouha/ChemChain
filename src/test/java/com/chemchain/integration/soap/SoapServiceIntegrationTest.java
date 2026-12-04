package com.chemchain.integration.soap;

import com.chemchain.app.AppConfig;
import com.chemchain.app.ChemChainServer;
import com.chemchain.dao.jdbc.JdbcChemicalSampleDao;
import com.chemchain.dao.jdbc.JdbcCustodyEventDao;
import com.chemchain.dao.jdbc.JdbcFacilityDao;
import com.chemchain.dao.jdbc.JdbcIntegrityAlertDao;
import com.chemchain.dao.jdbc.JdbcIntegrityReadingDao;
import com.chemchain.dao.jdbc.TransactionManager;
import com.chemchain.integration.soap.client.ChemChainPort;
import com.chemchain.integration.soap.client.ChemChainService;
import com.chemchain.integration.soap.client.ChemChainSoapFault;
import com.chemchain.integration.soap.client.GetSampleManifestRequest;
import com.chemchain.integration.soap.client.RegisterSampleRequest;
import com.chemchain.integration.soap.client.RegisterSampleResult;
import com.chemchain.integration.soap.client.SampleManifestResult;
import com.chemchain.integration.soap.client.SubmitReadingRequest;
import com.chemchain.integration.soap.client.SubmitReadingResult;
import com.chemchain.integration.xml.SampleManifestService;
import com.chemchain.integration.xml.xpath.ManifestXPathService;
import com.chemchain.service.AlertService;
import com.chemchain.service.CustodyService;
import com.chemchain.service.FacilityService;
import com.chemchain.service.IntegrityMonitoringService;
import com.chemchain.service.SampleService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SoapServiceIntegrationTest {

    private ChemChainServer server;
    private ChemChainPort soapPort;
    private SampleManifestService manifestValidator;
    private ManifestXPathService xPathService;

    private final List<Long> createdSampleIds = new ArrayList<>();

    @BeforeAll
    void startServerAndCreateGeneratedClient() throws Exception {
        Assumptions.assumeTrue(isPortOpen("localhost", 3306, 500),
                "Skipping SOAP integration tests: MySQL is not reachable on localhost:3306");

        server = ChemChainServer.start(AppConfig.load(), "127.0.0.1", 0, "127.0.0.1", 0);
        URL liveWsdlUrl = server.getSoapWsdlUri().toURL();

        ChemChainService generatedService = new ChemChainService(liveWsdlUrl);
        soapPort = generatedService.getChemChainPort();

        var ds = server.getDatabaseManager().getDataSource();
        var tx = new TransactionManager(ds);
        var facDao = new JdbcFacilityDao(ds);
        var sampleDao = new JdbcChemicalSampleDao(ds);
        var custodyDao = new JdbcCustodyEventDao(ds);
        var readingDao = new JdbcIntegrityReadingDao(ds);
        var alertDao = new JdbcIntegrityAlertDao(ds);

        manifestValidator = new SampleManifestService(
                new SampleService(sampleDao, facDao, custodyDao, tx),
                new FacilityService(facDao),
                new CustodyService(custodyDao, sampleDao, facDao, alertDao, tx),
                new IntegrityMonitoringService(readingDao, alertDao, sampleDao, facDao, tx),
                new AlertService(alertDao, sampleDao));
        xPathService = new ManifestXPathService();
    }

    @AfterAll
    void cleanupAndShutdown() throws SQLException {
        if (server == null) {
            return;
        }
        try (Connection conn = server.getDatabaseManager().getConnection()) {
            for (Long sampleId : createdSampleIds) {
                deleteBySampleId(conn, "integrity_alerts", sampleId);
                deleteBySampleId(conn, "integrity_readings", sampleId);
                deleteBySampleId(conn, "custody_events", sampleId);
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM chemical_samples WHERE id = ?")) {
                    ps.setLong(1, sampleId);
                    ps.executeUpdate();
                }
            }
        } finally {
            server.close();
        }
    }

    @Test
    void wsdlIsAccessibleAndExposesAllThreeOperations() throws Exception {
        HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        HttpRequest req = HttpRequest.newBuilder().uri(server.getSoapWsdlUri()).GET().build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, res.statusCode());
        String wsdl = res.body();
        assertTrue(wsdl.contains("ChemChainService"));
        assertTrue(wsdl.contains("registerExternalSample"));
        assertTrue(wsdl.contains("submitIntegrityReading"));
        assertTrue(wsdl.contains("getSampleManifest"));
        assertTrue(wsdl.contains("ChemChainFault"));
    }

    @Test
    void generatedClientExecutesFullSoapLifecycleAndManifestValidatesAgainstXsd() throws Exception {
        String sampleCode = "CHM-SP-" + suffix();

        // 1. Register external sample
        RegisterSampleRequest regReq = buildRegisterRequest(sampleCode);
        RegisterSampleResult regRes = soapPort.registerExternalSample(regReq);
        assertNotNull(regRes.getSampleId());
        createdSampleIds.add(regRes.getSampleId());
        assertEquals(sampleCode, regRes.getSampleCode());
        assertEquals("REGISTERED", regRes.getStatus());

        // 2. Submit valid integrity reading
        SubmitReadingRequest okReq = new SubmitReadingRequest();
        okReq.setSampleId(regRes.getSampleId());
        okReq.setSensorId("SOAP-SIM-01");
        okReq.setTemperatureC(new BigDecimal("6.00"));
        okReq.setHumidityPct(new BigDecimal("40.00"));
        okReq.setSealIntact(true);

        SubmitReadingResult okRes = soapPort.submitIntegrityReading(okReq);
        assertNotNull(okRes.getReadingId());
        assertEquals("OK", okRes.getIntegrityStatus());

        // 3. Submit breaching integrity reading -> BREACH + alert
        SubmitReadingRequest breachReq = new SubmitReadingRequest();
        breachReq.setSampleId(regRes.getSampleId());
        breachReq.setSensorId("SOAP-SIM-02");
        breachReq.setTemperatureC(new BigDecimal("29.50"));
        breachReq.setHumidityPct(new BigDecimal("70.00"));
        breachReq.setSealIntact(false);

        SubmitReadingResult breachRes = soapPort.submitIntegrityReading(breachReq);
        assertEquals("BREACH", breachRes.getIntegrityStatus());

        // 4. Retrieve manifest and validate against Stage 5 XSD & XPath
        GetSampleManifestRequest manifestReq = new GetSampleManifestRequest();
        manifestReq.setSampleCode(sampleCode);
        SampleManifestResult manifestRes = soapPort.getSampleManifest(manifestReq);

        assertEquals(sampleCode, manifestRes.getSampleCode());
        assertEquals("1.0", manifestRes.getSchemaVersion());
        String xml = manifestRes.getManifestXml();
        manifestValidator.validateXml(xml);

        assertEquals(sampleCode, xPathService.findSampleCode(xml));
        assertEquals(1, xPathService.countCustodyEvents(xml));
        assertEquals(List.of("SOAP-SIM-02"), xPathService.findBreachReadingSensors(xml));
        assertFalse(xPathService.findUnresolvedAlertMessages(xml).isEmpty());
    }

    @Test
    void mapsMissingSampleInvalidInputAndConflictToStructuredSoapFaults() throws Exception {
        // Missing sample -> NOT_FOUND
        GetSampleManifestRequest missingReq = new GetSampleManifestRequest();
        missingReq.setSampleId(999999L);
        ChemChainSoapFault notFoundFault = assertThrows(ChemChainSoapFault.class,
                () -> soapPort.getSampleManifest(missingReq));
        assertEquals("NOT_FOUND", notFoundFault.getFaultInfo().getErrorCode());

        // Invalid input (bad CAS & invalid hazard class) -> VALIDATION_ERROR
        RegisterSampleRequest badReq = buildRegisterRequest("CHM-BAD-" + suffix());
        badReq.setHazardClass("UNKNOWN_HAZARD");
        ChemChainSoapFault validationFault = assertThrows(ChemChainSoapFault.class,
                () -> soapPort.registerExternalSample(badReq));
        assertEquals("VALIDATION_ERROR", validationFault.getFaultInfo().getErrorCode());

        // Duplicate sample code -> CONFLICT
        String dupCode = "CHM-DP-" + suffix();
        RegisterSampleResult first = soapPort.registerExternalSample(buildRegisterRequest(dupCode));
        createdSampleIds.add(first.getSampleId());

        ChemChainSoapFault conflictFault = assertThrows(ChemChainSoapFault.class,
                () -> soapPort.registerExternalSample(buildRegisterRequest(dupCode)));
        assertEquals("CONFLICT", conflictFault.getFaultInfo().getErrorCode());
    }

    private RegisterSampleRequest buildRegisterRequest(String sampleCode) {
        RegisterSampleRequest req = new RegisterSampleRequest();
        req.setSampleCode(sampleCode);
        req.setChemicalName("Hydrogen Peroxide 30%");
        req.setCasNumber("7722-84-1");
        req.setBatchNumber("BATCH-SOAP-99");
        req.setHazardClass("OXIDIZER");
        req.setQuantity(new BigDecimal("500.00"));
        req.setUnit("mL");
        req.setMinTempC(new BigDecimal("2.00"));
        req.setMaxTempC(new BigDecimal("10.00"));
        req.setMaxHumidityPct(new BigDecimal("55.00"));
        req.setInitialFacilityId(1L);
        req.setHandlerName("Partner QA Chemist");
        req.setSealNumber("SEAL-SOAP-99");
        req.setNotes("Registered in SOAP integration test");
        return req;
    }

    private String suffix() {
        return String.valueOf(System.nanoTime() % 100000);
    }

    private void deleteBySampleId(Connection conn, String table, long sampleId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + table + " WHERE sample_id = ?")) {
            ps.setLong(1, sampleId);
            ps.executeUpdate();
        }
    }

    private boolean isPortOpen(String host, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }
}
