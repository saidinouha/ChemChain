package com.chemchain.service;

import com.chemchain.app.AppConfig;
import com.chemchain.app.DatabaseManager;
import com.chemchain.dao.ChemicalSampleDao;
import com.chemchain.dao.CustodyEventDao;
import com.chemchain.dao.DaoException;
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
import com.chemchain.model.ChemicalSample;
import com.chemchain.model.CustodyEvent;
import com.chemchain.model.Facility;
import com.chemchain.model.IntegrityAlert;
import com.chemchain.model.IntegrityReading;
import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;
import com.chemchain.model.enums.CustodyAction;
import com.chemchain.model.enums.FacilityType;
import com.chemchain.model.enums.HazardClass;
import com.chemchain.model.enums.IntegrityStatus;
import com.chemchain.model.enums.SampleStatus;
import com.chemchain.service.exception.ConflictException;
import com.chemchain.service.exception.NotFoundException;
import com.chemchain.service.exception.ValidationException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ServiceIntegrationTest {

    private DatabaseManager db;
    private TransactionManager txManager;

    private FacilityDao facilityDao;
    private ChemicalSampleDao sampleDao;
    private CustodyEventDao custodyEventDao;
    private IntegrityReadingDao readingDao;
    private IntegrityAlertDao alertDao;

    private FacilityService facilityService;
    private SampleService sampleService;
    private CustodyService custodyService;
    private IntegrityMonitoringService monitoringService;
    private AlertService alertService;

    private final List<Long> createdSampleIds = new ArrayList<>();
    private final List<Long> createdFacilityIds = new ArrayList<>();

    @BeforeAll
    void setUp() {
        Assumptions.assumeTrue(isPortOpen("localhost", 3306, 500),
                "Skipping service integration tests: MySQL is not reachable on localhost:3306");

        db = new DatabaseManager(AppConfig.load());
        new SqlScriptRunner(db.getDataSource()).initializeSchemaAndSeedIfEmpty();

        txManager = new TransactionManager(db.getDataSource());
        facilityDao = new JdbcFacilityDao(db.getDataSource());
        sampleDao = new JdbcChemicalSampleDao(db.getDataSource());
        custodyEventDao = new JdbcCustodyEventDao(db.getDataSource());
        readingDao = new JdbcIntegrityReadingDao(db.getDataSource());
        alertDao = new JdbcIntegrityAlertDao(db.getDataSource());

        facilityService = new FacilityService(facilityDao);
        sampleService = new SampleService(sampleDao, facilityDao, custodyEventDao, txManager);
        custodyService = new CustodyService(custodyEventDao, sampleDao, facilityDao, alertDao, txManager);
        monitoringService = new IntegrityMonitoringService(readingDao, alertDao, sampleDao, facilityDao, txManager);
        alertService = new AlertService(alertDao, sampleDao);
    }

    @AfterAll
    void cleanUpTestRecords() throws SQLException {
        if (db == null) {
            return;
        }
        try (Connection conn = db.getConnection()) {
            for (Long sampleId : createdSampleIds) {
                deleteBySampleId(conn, "integrity_alerts", sampleId);
                deleteBySampleId(conn, "integrity_readings", sampleId);
                deleteBySampleId(conn, "custody_events", sampleId);
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM chemical_samples WHERE id = ?")) {
                    ps.setLong(1, sampleId);
                    ps.executeUpdate();
                }
            }
            for (Long facilityId : createdFacilityIds) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM facilities WHERE id = ?")) {
                    ps.setLong(1, facilityId);
                    ps.executeUpdate();
                }
            }
        } finally {
            db.close();
        }
    }

    @Test
    void facilityAndSampleCrudWithDuplicateAndHistoryPreservation() {
        Facility f1 = createFacility("FAC-SV1-" + suffix(), FacilityType.SYNTHESIS_LAB);
        Facility f2 = createFacility("FAC-SV2-" + suffix(), FacilityType.STORAGE_VAULT);

        f1.setName("Updated Synthesis Facility");
        Facility updatedFac = facilityService.updateFacility(f1.getId(), f1);
        assertEquals("Updated Synthesis Facility", updatedFac.getName());

        // Duplicate facility code rejected.
        Facility dupFac = buildFacility(f1.getCode(), FacilityType.TESTING_LAB);
        assertThrows(ConflictException.class, () -> facilityService.createFacility(dupFac));

        // Sample with no history can be updated and deleted.
        ChemicalSample disposable = sampleService.createSample(buildSample("CHM-SD-" + suffix(), f1.getId()));
        createdSampleIds.add(disposable.getId());
        disposable.setChemicalName("Methanol HPLC");
        ChemicalSample updatedSample = sampleService.updateSample(disposable.getId(), disposable);
        assertEquals("Methanol HPLC", updatedSample.getChemicalName());

        // Duplicate sample code rejected.
        ChemicalSample dupSample = buildSample(disposable.getSampleCode(), f1.getId());
        assertThrows(ConflictException.class, () -> sampleService.createSample(dupSample));

        sampleService.deleteSample(disposable.getId());
        createdSampleIds.remove(disposable.getId());
        assertThrows(NotFoundException.class, () -> sampleService.getSampleById(disposable.getId()));

        // Sample registered with initial custody cannot be deleted (history preserved).
        ChemicalSample tracked = sampleService.registerSample(
                buildSample("CHM-SH-" + suffix(), f1.getId()),
                "Dr. Alice Moreau", "SEAL-SV-1", "Initial registration");
        createdSampleIds.add(tracked.getId());

        ConflictException deleteBlocked = assertThrows(ConflictException.class,
                () -> sampleService.deleteSample(tracked.getId()));
        assertTrue(deleteBlocked.getCause() instanceof DaoException);
        assertEquals(1, custodyService.getCustodyHistory(tracked.getId()).size());

        // Referenced facility also cannot be deleted.
        assertThrows(ConflictException.class, () -> facilityService.deleteFacility(f1.getId()));
        assertNotNull(facilityService.getFacilityById(f2.getId()));
    }

    @Test
    void successfulTransferAndFailedTransferRollback() {
        Facility origin = createFacility("FAC-TR1-" + suffix(), FacilityType.SYNTHESIS_LAB);
        Facility hub = createFacility("FAC-TR2-" + suffix(), FacilityType.TRANSIT_HUB);
        Facility vault = createFacility("FAC-TR3-" + suffix(), FacilityType.STORAGE_VAULT);

        ChemicalSample sample = sampleService.registerSample(
                buildSample("CHM-TR-" + suffix(), origin.getId()),
                "Dr. Karim Haddad", "SEAL-TR-100", "Registered at origin");
        createdSampleIds.add(sample.getId());

        // Transfer to transit hub updates location + status and appends custody event.
        CustodyEvent dispatchEvent = custodyService.transferSample(
                sample.getId(), hub.getId(), "Courier Nadia", CustodyAction.DISPATCHED,
                "SEAL-TR-100", true, "Loaded in cold truck");
        assertEquals(origin.getId(), dispatchEvent.getFromFacilityId());
        assertEquals(hub.getId(), dispatchEvent.getToFacilityId());

        ChemicalSample afterDispatch = sampleService.getSampleById(sample.getId());
        assertEquals(hub.getId(), afterDispatch.getCurrentFacilityId());
        assertEquals(SampleStatus.IN_TRANSIT, afterDispatch.getStatus());

        // Same-facility transfer rejected before transaction.
        assertThrows(ValidationException.class, () -> custodyService.transferSample(
                sample.getId(), hub.getId(), "Courier Nadia", "SEAL-TR-100", true, "No-op"));

        // Missing destination facility rejected.
        assertThrows(NotFoundException.class, () -> custodyService.transferSample(
                sample.getId(), 999999L, "Courier Nadia", "SEAL-TR-100", true, "Invalid dest"));

        // Simulated mid-transaction failure during custody event insert must roll back sample location & status.
        CustodyEventDao failingCustodyDao = new CustodyEventDao() {
            @Override
            public CustodyEvent create(CustodyEvent event) {
                return custodyEventDao.create(event);
            }

            @Override
            public CustodyEvent create(Connection conn, CustodyEvent event) {
                throw new DaoException("Simulated custody insert failure");
            }

            @Override
            public Optional<CustodyEvent> findById(long id) {
                return custodyEventDao.findById(id);
            }

            @Override
            public List<CustodyEvent> findBySampleId(long sampleId) {
                return custodyEventDao.findBySampleId(sampleId);
            }

            @Override
            public List<CustodyEvent> findAll() {
                return custodyEventDao.findAll();
            }
        };

        CustodyService failingTransferService =
                new CustodyService(failingCustodyDao, sampleDao, facilityDao, alertDao, txManager);

        assertThrows(DaoException.class, () -> failingTransferService.transferSample(
                sample.getId(), vault.getId(), "Courier Nadia", CustodyAction.RECEIVED,
                "SEAL-TR-100", true, "Should rollback"));

        // Location & status must remain at hub (IN_TRANSIT), and custody history remains 2 events.
        ChemicalSample afterRollback = sampleService.getSampleById(sample.getId());
        assertEquals(hub.getId(), afterRollback.getCurrentFacilityId());
        assertEquals(SampleStatus.IN_TRANSIT, afterRollback.getStatus());
        assertEquals(2, custodyService.getCustodyHistory(sample.getId()).size());
    }

    @Test
    void integrityMonitoringRulesDuplicateAlertPreventionAndResolution() {
        Facility storage = createFacility("FAC-MON-" + suffix(), FacilityType.STORAGE_VAULT);
        ChemicalSample sample = sampleService.registerSample(
                buildSample("CHM-MN-" + suffix(), storage.getId()),
                "Dr. Claire Dupont", "SEAL-MN-1", "Stored for monitoring");
        createdSampleIds.add(sample.getId());

        // 1. Reading within limits [2.00..10.00] C, humidity <= 50.00%, seal intact -> OK, zero alerts.
        IntegrityReading okReading = monitoringService.recordReading(
                buildReading(sample.getId(), "SIM-01", "5.50", "40.00", true));
        assertEquals(IntegrityStatus.OK, okReading.getIntegrityStatus());
        assertTrue(alertService.getAlertsBySample(sample.getId()).isEmpty());
        assertEquals(SampleStatus.REGISTERED, sampleService.getSampleById(sample.getId()).getStatus());

        // 2. Low temperature excursion (< 2.00 C) -> BREACH + TEMPERATURE_EXCURSION alert + COMPROMISED.
        IntegrityReading coldBreach = monitoringService.recordReading(
                buildReading(sample.getId(), "SIM-01", "-1.25", "40.00", true));
        assertEquals(IntegrityStatus.BREACH, coldBreach.getIntegrityStatus());
        assertEquals(SampleStatus.COMPROMISED, sampleService.getSampleById(sample.getId()).getStatus());

        List<IntegrityAlert> alertsAfterCold = alertService.getAlertsBySample(sample.getId());
        assertEquals(1, alertsAfterCold.size());
        assertEquals(AlertType.TEMPERATURE_EXCURSION, alertsAfterCold.get(0).getAlertType());
        assertEquals(AlertSeverity.HIGH, alertsAfterCold.get(0).getSeverity());

        // 3. Second temperature excursion while TEMPERATURE_EXCURSION is still OPEN -> reading saved, NO duplicate alert.
        IntegrityReading hotBreach = monitoringService.recordReading(
                buildReading(sample.getId(), "SIM-01", "19.00", "40.00", true));
        assertEquals(IntegrityStatus.BREACH, hotBreach.getIntegrityStatus());
        assertEquals(1, alertService.getAlertsBySample(sample.getId()).size(),
                "Must not create duplicate OPEN alert for same sample and alert type");
        assertEquals(3, monitoringService.getReadingsForSample(sample.getId()).size());

        // 4. Combined humidity + broken seal violation -> adds HUMIDITY_EXCURSION + SEAL_TAMPERED (still 1 temp alert).
        monitoringService.recordReading(buildReading(sample.getId(), "SIM-02", "18.50", "68.00", false));
        List<IntegrityAlert> alertsAllTypes = alertService.getAlertsBySample(sample.getId());
        assertEquals(3, alertsAllTypes.size());

        List<IntegrityAlert> criticalOpen = alertService.getAlerts(
                AlertSeverity.CRITICAL, AlertType.SEAL_TAMPERED, false);
        assertTrue(criticalOpen.stream().anyMatch(a -> a.getSampleId().equals(sample.getId())));

        // 5. Resolve alert and verify invalid second resolution fails.
        IntegrityAlert tempAlert = alertsAfterCold.get(0);
        IntegrityAlert resolved = alertService.resolveAlert(tempAlert.getId(), "QA Supervisor");
        assertTrue(resolved.isResolved());
        assertEquals("QA Supervisor", resolved.getResolvedBy());
        assertNotNull(resolved.getResolvedAt());
        assertThrows(ConflictException.class, () -> alertService.resolveAlert(tempAlert.getId(), "QA Supervisor"));

        // Once resolved, a new temperature breach may create a fresh open alert.
        monitoringService.recordReading(buildReading(sample.getId(), "SIM-01", "22.00", "40.00", true));
        long tempAlertCount = alertService.getAlertsBySample(sample.getId()).stream()
                .filter(a -> a.getAlertType() == AlertType.TEMPERATURE_EXCURSION)
                .count();
        assertEquals(2, tempAlertCount);
        assertFalse(alertService.getAlerts(null, AlertType.TEMPERATURE_EXCURSION, false).isEmpty());
    }

    private Facility createFacility(String code, FacilityType type) {
        Facility saved = facilityService.createFacility(buildFacility(code, type));
        createdFacilityIds.add(saved.getId());
        return saved;
    }

    private Facility buildFacility(String code, FacilityType type) {
        Facility f = new Facility();
        f.setCode(code);
        f.setName("Service Test " + code);
        f.setFacilityType(type);
        f.setLocation("Lyon, France");
        f.setContactEmail("qa@chemchain.local");
        return f;
    }

    private ChemicalSample buildSample(String sampleCode, long facilityId) {
        ChemicalSample s = new ChemicalSample();
        s.setSampleCode(sampleCode);
        s.setChemicalName("Hydrogen Peroxide 30%");
        s.setCasNumber("7722-84-1");
        s.setBatchNumber("BATCH-SVC-01");
        s.setHazardClass(HazardClass.OXIDIZER);
        s.setQuantity(new BigDecimal("500.00"));
        s.setUnit("mL");
        s.setMinTempC(new BigDecimal("2.00"));
        s.setMaxTempC(new BigDecimal("10.00"));
        s.setMaxHumidityPct(new BigDecimal("50.00"));
        s.setCurrentFacilityId(facilityId);
        return s;
    }

    private IntegrityReading buildReading(long sampleId, String sensorId, String temp, String humidity, boolean sealIntact) {
        IntegrityReading r = new IntegrityReading();
        r.setSampleId(sampleId);
        r.setSensorId(sensorId);
        r.setTemperatureC(new BigDecimal(temp));
        r.setHumidityPct(new BigDecimal(humidity));
        r.setSealIntact(sealIntact);
        return r;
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
