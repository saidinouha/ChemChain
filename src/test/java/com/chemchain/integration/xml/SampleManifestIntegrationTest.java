package com.chemchain.integration.xml;

import com.chemchain.app.AppConfig;
import com.chemchain.app.DatabaseManager;
import com.chemchain.dao.ChemicalSampleDao;
import com.chemchain.dao.CustodyEventDao;
import com.chemchain.dao.FacilityDao;
import com.chemchain.dao.IntegrityAlertDao;
import com.chemchain.dao.IntegrityReadingDao;
import com.chemchain.dao.jdbc.JdbcChemicalSampleDao;
import com.chemchain.dao.jdbc.JdbcCustodyEventDao;
import com.chemchain.dao.jdbc.JdbcFacilityDao;
import com.chemchain.dao.jdbc.JdbcIntegrityAlertDao;
import com.chemchain.dao.jdbc.JdbcIntegrityReadingDao;
import com.chemchain.dao.jdbc.SqlScriptRunner;
import com.chemchain.dao.jdbc.TransactionManager;
import com.chemchain.integration.xml.model.SampleManifest;
import com.chemchain.integration.xml.xpath.ManifestXPathService;
import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.service.AlertService;
import com.chemchain.service.CustodyService;
import com.chemchain.service.FacilityService;
import com.chemchain.service.IntegrityMonitoringService;
import com.chemchain.service.SampleService;
import com.chemchain.service.exception.NotFoundException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SampleManifestIntegrationTest {

    private DatabaseManager db;
    private SampleManifestService manifestService;
    private ManifestXPathService xPathService;

    @BeforeAll
    void setUp() {
        Assumptions.assumeTrue(isPortOpen("localhost", 3306, 500),
                "Skipping manifest DB integration test: MySQL is not reachable on localhost:3306");

        db = new DatabaseManager(AppConfig.load());
        new SqlScriptRunner(db.getDataSource()).initializeSchemaAndSeedIfEmpty();

        TransactionManager txManager = new TransactionManager(db.getDataSource());
        FacilityDao facilityDao = new JdbcFacilityDao(db.getDataSource());
        ChemicalSampleDao sampleDao = new JdbcChemicalSampleDao(db.getDataSource());
        CustodyEventDao custodyEventDao = new JdbcCustodyEventDao(db.getDataSource());
        IntegrityReadingDao readingDao = new JdbcIntegrityReadingDao(db.getDataSource());
        IntegrityAlertDao alertDao = new JdbcIntegrityAlertDao(db.getDataSource());

        FacilityService facilityService = new FacilityService(facilityDao);
        SampleService sampleService = new SampleService(sampleDao, facilityDao, custodyEventDao, txManager);
        CustodyService custodyService = new CustodyService(custodyEventDao, sampleDao, facilityDao, alertDao, txManager);
        IntegrityMonitoringService monitoringService = new IntegrityMonitoringService(
                readingDao, alertDao, sampleDao, facilityDao, txManager);
        AlertService alertService = new AlertService(alertDao, sampleDao);

        manifestService = new SampleManifestService(
                sampleService, facilityService, custodyService, monitoringService, alertService);
        xPathService = new ManifestXPathService();
    }

    @AfterAll
    void tearDown() {
        if (db != null) {
            db.close();
        }
    }

    @Test
    void generatesValidManifestXmlFromSeededSampleAndQueriesWithXPath() {
        SampleManifest manifest = manifestService.generateManifestByCode("CHM-2026-0003");
        String xml = manifestService.marshalToXml(manifest);

        manifestService.validateXml(xml);
        SampleManifest unmarshalled = manifestService.unmarshalFromXml(xml);

        assertEquals("CHM-2026-0003", unmarshalled.getSample().getSampleCode());
        assertEquals("CHM-2026-0003", xPathService.findSampleCode(xml));
        assertEquals("Hydrogen Peroxide 30%", xPathService.findChemicalName(xml));
        assertEquals("Central Analytical Testing Lab", xPathService.findCurrentFacilityName(xml));
        assertEquals(2, xPathService.countCustodyEvents(xml));

        List<String> breachSensors = xPathService.findBreachReadingSensors(xml);
        assertEquals(List.of("SIM-LAB-T07"), breachSensors);

        List<String> unresolved = xPathService.findUnresolvedAlertMessages(xml);
        assertEquals(2, unresolved.size());

        List<String> critical = xPathService.findAlertMessagesBySeverity(xml, AlertSeverity.CRITICAL);
        assertEquals(1, critical.size());
        assertTrue(critical.get(0).contains("SEAL-9003"));

        assertThrows(NotFoundException.class, () -> manifestService.generateManifest(999999L));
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
