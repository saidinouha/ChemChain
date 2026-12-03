package com.chemchain.dao.jdbc;

import com.chemchain.app.AppConfig;
import com.chemchain.app.DatabaseManager;
import com.chemchain.dao.ChemicalSampleDao;
import com.chemchain.dao.CustodyEventDao;
import com.chemchain.dao.DaoException;
import com.chemchain.dao.FacilityDao;
import com.chemchain.dao.IntegrityAlertDao;
import com.chemchain.dao.IntegrityReadingDao;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DaoIntegrationTest {

    private DatabaseManager db;
    private TransactionManager txManager;
    private FacilityDao facilityDao;
    private ChemicalSampleDao sampleDao;
    private CustodyEventDao custodyEventDao;
    private IntegrityReadingDao readingDao;
    private IntegrityAlertDao alertDao;

    private final List<Long> createdAlertIds = new ArrayList<>();
    private final List<Long> createdReadingIds = new ArrayList<>();
    private final List<Long> createdCustodyEventIds = new ArrayList<>();
    private final List<Long> createdSampleIds = new ArrayList<>();
    private final List<Long> createdFacilityIds = new ArrayList<>();

    @BeforeAll
    void setUp() {
        Assumptions.assumeTrue(isPortOpen("localhost", 3306, 500),
                "Skipping DAO integration tests: MySQL is not reachable on localhost:3306");

        db = new DatabaseManager(AppConfig.load());
        new SqlScriptRunner(db.getDataSource()).initializeSchemaAndSeedIfEmpty();

        txManager = new TransactionManager(db.getDataSource());
        facilityDao = new JdbcFacilityDao(db.getDataSource());
        sampleDao = new JdbcChemicalSampleDao(db.getDataSource());
        custodyEventDao = new JdbcCustodyEventDao(db.getDataSource());
        readingDao = new JdbcIntegrityReadingDao(db.getDataSource());
        alertDao = new JdbcIntegrityAlertDao(db.getDataSource());
    }

    @AfterAll
    void cleanUpTestRows() throws SQLException {
        if (db == null) {
            return;
        }
        try (Connection conn = db.getConnection()) {
            deleteByIds(conn, "integrity_alerts", createdAlertIds);
            deleteByIds(conn, "integrity_readings", createdReadingIds);
            deleteByIds(conn, "custody_events", createdCustodyEventIds);
            deleteByIds(conn, "chemical_samples", createdSampleIds);
            deleteByIds(conn, "facilities", createdFacilityIds);
        } finally {
            db.close();
        }
    }

    @Test
    void sqlScriptParserPreservesSemicolonsInsideStringLiterals() {
        String sql = "INSERT INTO alerts VALUES ('a;b'); INSERT INTO alerts VALUES ('ok');";
        List<String> statements = SqlScriptRunner.parseSqlStatements(sql);
        assertEquals(2, statements.size());
        assertTrue(statements.get(0).contains("'a;b'"));
    }

    @Test
    void facilityCrudAndRestrictConstraint() {
        String code = "FAC-TST-" + System.nanoTime() % 100000;
        Facility facility = new Facility();
        facility.setCode(code);
        facility.setName("Temporary Integration Lab");
        facility.setFacilityType(FacilityType.TESTING_LAB);
        facility.setLocation("Nice, France");
        facility.setContactEmail("temp-lab@chemchain.local");

        Facility created = facilityDao.create(facility);
        createdFacilityIds.add(created.getId());
        assertNotNull(created.getId());
        assertNotNull(created.getCreatedAt());

        Optional<Facility> byCode = facilityDao.findByCode(code);
        assertTrue(byCode.isPresent());
        assertEquals("Temporary Integration Lab", byCode.get().getName());

        created.setName("Updated Integration Lab");
        assertTrue(facilityDao.update(created));
        assertEquals("Updated Integration Lab", facilityDao.findById(created.getId()).orElseThrow().getName());

        // Seeded facility id=1 is referenced by samples & custody events -> ON DELETE RESTRICT must block deletion.
        DaoException fkEx = assertThrows(DaoException.class, () -> facilityDao.deleteById(1L));
        assertTrue(fkEx.isForeignKeyViolation(), "Expected foreign-key violation deleting referenced facility");

        // Unreferenced test facility can be deleted cleanly.
        assertTrue(facilityDao.deleteById(created.getId()));
        assertTrue(facilityDao.findById(created.getId()).isEmpty());
        createdFacilityIds.remove(created.getId());
    }

    @Test
    void sampleCrudAndCustodyHistoryPreservation() {
        Facility facility = createTestFacility("FAC-SMP-" + System.nanoTime() % 100000);

        // 1. Sample with no history can be created, updated, filtered, and deleted.
        ChemicalSample disposable = buildSample("CHM-DEL-" + System.nanoTime() % 100000, facility.getId());
        ChemicalSample savedDisposable = sampleDao.create(disposable);
        createdSampleIds.add(savedDisposable.getId());

        assertTrue(sampleDao.findBySampleCode(savedDisposable.getSampleCode()).isPresent());
        savedDisposable.setChemicalName("Updated Ethanol");
        assertTrue(sampleDao.update(savedDisposable));
        assertEquals("Updated Ethanol", sampleDao.findById(savedDisposable.getId()).orElseThrow().getChemicalName());

        List<ChemicalSample> filtered = sampleDao.findByFilters(
                SampleStatus.REGISTERED, HazardClass.FLAMMABLE, facility.getId(), "Updated Ethanol");
        assertEquals(1, filtered.size());

        assertTrue(sampleDao.deleteById(savedDisposable.getId()));
        createdSampleIds.remove(savedDisposable.getId());

        // 2. Sample with custody history must NOT be deleted (ON DELETE RESTRICT preserves history).
        ChemicalSample tracked = buildSample("CHM-HIS-" + System.nanoTime() % 100000, facility.getId());
        ChemicalSample savedTracked = sampleDao.create(tracked);
        createdSampleIds.add(savedTracked.getId());

        CustodyEvent initialEvent = new CustodyEvent();
        initialEvent.setSampleId(savedTracked.getId());
        initialEvent.setFromFacilityId(null);
        initialEvent.setToFacilityId(facility.getId());
        initialEvent.setHandlerName("QA Inspector");
        initialEvent.setActionType(CustodyAction.REGISTERED);
        initialEvent.setSealNumber("SEAL-TEST-1");
        initialEvent.setSealIntact(true);
        initialEvent.setNotes("Initial registration");
        CustodyEvent savedEvent = custodyEventDao.create(initialEvent);
        createdCustodyEventIds.add(savedEvent.getId());

        DaoException fkEx = assertThrows(DaoException.class, () -> sampleDao.deleteById(savedTracked.getId()));
        assertTrue(fkEx.isForeignKeyViolation(), "Deleting a sample with custody events must fail with FK violation");
        assertEquals(1, custodyEventDao.findBySampleId(savedTracked.getId()).size(),
                "Custody event history must remain intact after failed delete");
    }

    @Test
    void readingAlertAndTransactionalLifecycleCommitAndRollback() {
        Facility origin = createTestFacility("FAC-ORG-" + System.nanoTime() % 100000);
        Facility dest = createTestFacility("FAC-DST-" + System.nanoTime() % 100000);

        String committedCode = "CHM-TX-" + System.nanoTime() % 100000;
        ChemicalSample createdSample = txManager.executeInTransaction(conn -> {
            ChemicalSample sample = sampleDao.create(conn, buildSample(committedCode, origin.getId()));
            CustodyEvent reg = new CustodyEvent();
            reg.setSampleId(sample.getId());
            reg.setToFacilityId(origin.getId());
            reg.setHandlerName("Tx Handler");
            reg.setActionType(CustodyAction.REGISTERED);
            reg.setSealNumber("SEAL-TX-1");
            reg.setSealIntact(true);
            CustodyEvent savedReg = custodyEventDao.create(conn, reg);
            createdCustodyEventIds.add(savedReg.getId());
            return sample;
        });
        createdSampleIds.add(createdSample.getId());

        // Atomic transfer updates both custody_events and chemical_samples.
        txManager.runInTransaction(conn -> {
            CustodyEvent transfer = new CustodyEvent();
            transfer.setSampleId(createdSample.getId());
            transfer.setFromFacilityId(origin.getId());
            transfer.setToFacilityId(dest.getId());
            transfer.setHandlerName("Carrier A");
            transfer.setActionType(CustodyAction.TRANSFERRED);
            transfer.setSealNumber("SEAL-TX-1");
            transfer.setSealIntact(true);
            transfer.setEventTimestamp(LocalDateTime.now().plusMinutes(1).withNano(0));
            CustodyEvent savedTransfer = custodyEventDao.create(conn, transfer);
            createdCustodyEventIds.add(savedTransfer.getId());
            sampleDao.updateLocationAndStatus(conn, createdSample.getId(), dest.getId(), SampleStatus.IN_STORAGE);
        });

        ChemicalSample reloaded = sampleDao.findById(createdSample.getId()).orElseThrow();
        assertEquals(dest.getId(), reloaded.getCurrentFacilityId());
        assertEquals(SampleStatus.IN_STORAGE, reloaded.getStatus());
        assertEquals(2, custodyEventDao.findBySampleId(createdSample.getId()).size());

        // Reading + Alert + Status transition in one transaction.
        IntegrityAlert createdAlert = txManager.executeInTransaction(conn -> {
            IntegrityReading reading = new IntegrityReading();
            reading.setSampleId(createdSample.getId());
            reading.setFacilityId(dest.getId());
            reading.setSensorId("SIM-UNIT-1");
            reading.setTemperatureC(new BigDecimal("35.50"));
            reading.setHumidityPct(new BigDecimal("72.00"));
            reading.setSealIntact(false);
            reading.setIntegrityStatus(IntegrityStatus.BREACH);
            IntegrityReading savedReading = readingDao.create(conn, reading);
            createdReadingIds.add(savedReading.getId());

            IntegrityAlert alert = new IntegrityAlert();
            alert.setSampleId(createdSample.getId());
            alert.setReadingId(savedReading.getId());
            alert.setAlertType(AlertType.TEMPERATURE_EXCURSION);
            alert.setSeverity(AlertSeverity.CRITICAL);
            alert.setMessage("Integration test breach");
            alert.setResolved(false);
            IntegrityAlert savedAlert = alertDao.create(conn, alert);
            createdAlertIds.add(savedAlert.getId());

            sampleDao.updateStatus(conn, createdSample.getId(), SampleStatus.COMPROMISED);
            return savedAlert;
        });

        assertEquals(SampleStatus.COMPROMISED, sampleDao.findById(createdSample.getId()).orElseThrow().getStatus());
        assertFalse(createdAlert.isResolved());
        assertTrue(alertDao.resolve(createdAlert.getId(), "Lead Chemist", LocalDateTime.now().withNano(0)));
        assertTrue(alertDao.findById(createdAlert.getId()).orElseThrow().isResolved());
        assertFalse(readingDao.findBySampleId(createdSample.getId()).isEmpty());

        // Rollback verification: exception mid-transaction must leave zero persisted rows.
        String rolledBackCode = "CHM-RB-" + System.nanoTime() % 100000;
        assertThrows(RuntimeException.class, () -> txManager.runInTransaction(conn -> {
            sampleDao.create(conn, buildSample(rolledBackCode, origin.getId()));
            throw new IllegalStateException("Simulated failure mid-transaction");
        }));
        assertTrue(sampleDao.findBySampleCode(rolledBackCode).isEmpty(),
                "Rolled-back sample must not exist in MySQL");
    }

    private Facility createTestFacility(String code) {
        Facility f = new Facility();
        f.setCode(code);
        f.setName("Test Facility " + code);
        f.setFacilityType(FacilityType.STORAGE_VAULT);
        f.setLocation("Test City");
        f.setContactEmail("test@chemchain.local");
        Facility saved = facilityDao.create(f);
        createdFacilityIds.add(saved.getId());
        return saved;
    }

    private ChemicalSample buildSample(String sampleCode, long facilityId) {
        ChemicalSample s = new ChemicalSample();
        s.setSampleCode(sampleCode);
        s.setChemicalName("Ethanol 99%");
        s.setCasNumber("64-17-5");
        s.setBatchNumber("BATCH-TEST-01");
        s.setHazardClass(HazardClass.FLAMMABLE);
        s.setQuantity(new BigDecimal("100.00"));
        s.setUnit("mL");
        s.setMinTempC(new BigDecimal("10.00"));
        s.setMaxTempC(new BigDecimal("25.00"));
        s.setMaxHumidityPct(new BigDecimal("50.00"));
        s.setCurrentFacilityId(facilityId);
        s.setStatus(SampleStatus.REGISTERED);
        return s;
    }

    private void deleteByIds(Connection conn, String table, List<Long> ids) throws SQLException {
        if (ids.isEmpty()) {
            return;
        }
        String sql = "DELETE FROM " + table + " WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Long id : ids) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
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
