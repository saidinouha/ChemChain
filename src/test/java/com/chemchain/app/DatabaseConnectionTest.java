package com.chemchain.app;

import com.chemchain.dao.jdbc.SqlScriptRunner;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseConnectionTest {

    @Test
    void applicationPropertiesHasNoHardcodedPasswordAndEnvOverridesWork() throws IOException {
        Properties baseProps = new Properties();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            assertNotNull(in, "application.properties must exist on classpath");
            baseProps.load(in);
        }
        assertEquals("", baseProps.getProperty("db.password", ""),
                "application.properties must not contain a hardcoded password");

        AppConfig overridden = AppConfig.load(Map.of(
                "CHEMCHAIN_DB_URL", "jdbc:mysql://localhost:3306/chemchain_test",
                "CHEMCHAIN_DB_USER", "chem_user",
                "CHEMCHAIN_DB_PASSWORD", "test-override"
        ));
        assertEquals("jdbc:mysql://localhost:3306/chemchain_test", overridden.getDbUrl());
        assertEquals("chem_user", overridden.getDbUsername());
        assertEquals("test-override", overridden.getDbPassword());
    }

    @Test
    void verifiesLiveMySqlConnectionSchemaAndIdempotentSeed() throws SQLException {
        Assumptions.assumeTrue(isPortOpen("localhost", 3306, 500),
                "Skipping live MySQL connection test: no MySQL server listening on localhost:3306");

        AppConfig config = AppConfig.load();
        try (DatabaseManager db = new DatabaseManager(config)) {
            assertTrue(db.testConnection(), "Expected SELECT 1 to succeed against MySQL");

            SqlScriptRunner runner = new SqlScriptRunner(db.getDataSource());
            runner.initializeSchemaAndSeedIfEmpty();

            // Re-running must be a no-op and never duplicate seed data.
            SqlScriptRunner.InitResult secondRun = runner.initializeSchemaAndSeedIfEmpty();
            assertFalse(secondRun.schemaApplied(), "Schema should not be re-applied when tables already exist");
            assertFalse(secondRun.seedApplied(), "Seed script must not run again when data already exists");

            Set<String> tables = new HashSet<>();
            try (Connection conn = db.getConnection()) {
                DatabaseMetaData meta = conn.getMetaData();
                try (ResultSet rs = meta.getTables(conn.getCatalog(), null, "%", new String[]{"TABLE"})) {
                    while (rs.next()) {
                        tables.add(rs.getString("TABLE_NAME").toLowerCase());
                    }
                }

                assertTrue(tables.contains("facilities"), "Missing table: facilities");
                assertTrue(tables.contains("chemical_samples"), "Missing table: chemical_samples");
                assertTrue(tables.contains("custody_events"), "Missing table: custody_events");
                assertTrue(tables.contains("integrity_readings"), "Missing table: integrity_readings");
                assertTrue(tables.contains("integrity_alerts"), "Missing table: integrity_alerts");

                assertTrue(countRows(conn, "facilities") >= 4, "Expected seeded facilities");
                assertTrue(countRows(conn, "chemical_samples") >= 4, "Expected seeded samples");
                assertTrue(countRows(conn, "custody_events") >= 7, "Expected seeded custody events");
            }
        }
    }

    private long countRows(Connection conn, String table) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM " + table);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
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
