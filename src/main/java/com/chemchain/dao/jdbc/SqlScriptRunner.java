package com.chemchain.dao.jdbc;

import com.chemchain.dao.DaoException;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Applies {@code db/schema.sql} and {@code db/seed.sql} idempotently without duplicating seed records.
 */
public class SqlScriptRunner {

    private static final List<String> REQUIRED_TABLES = List.of(
            "facilities",
            "chemical_samples",
            "custody_events",
            "integrity_readings",
            "integrity_alerts"
    );

    private final DataSource dataSource;

    public SqlScriptRunner(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Creates missing tables from {@code db/schema.sql} and seeds data from {@code db/seed.sql}
     * only if the database currently contains no facilities.
     *
     * @return summary indicating whether schema and/or seed scripts were applied
     */
    public InitResult initializeSchemaAndSeedIfEmpty() {
        boolean schemaApplied = false;
        boolean seedApplied = false;

        if (!allRequiredTablesExist()) {
            executeScript("db/schema.sql", false);
            schemaApplied = true;
        }

        if (countRows("facilities") == 0) {
            executeScript("db/seed.sql", true);
            seedApplied = true;
        }

        return new InitResult(schemaApplied, seedApplied);
    }

    public boolean allRequiredTablesExist() {
        Set<String> existing = new HashSet<>();
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(conn.getCatalog(), null, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    existing.add(rs.getString("TABLE_NAME").toLowerCase());
                }
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to inspect database metadata", ex);
        }
        return existing.containsAll(REQUIRED_TABLES);
    }

    private long countRows(String tableName) {
        String sql = "SELECT COUNT(*) FROM " + tableName;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException ex) {
            throw new DaoException("Failed to count rows in table " + tableName, ex);
        }
    }

    private void executeScript(String resourcePath, boolean transactional) {
        List<String> statements = parseSqlStatements(loadResource(resourcePath));
        try (Connection conn = dataSource.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            if (transactional) {
                conn.setAutoCommit(false);
            }
            try (Statement stmt = conn.createStatement()) {
                for (String sql : statements) {
                    String upper = sql.trim().toUpperCase();
                    // Connection is already bound to the target schema (e.g. chemchain_user on chemchain.*).
                    if (upper.startsWith("CREATE DATABASE") || upper.startsWith("USE ")) {
                        continue;
                    }
                    stmt.execute(sql);
                }
                if (transactional) {
                    conn.commit();
                }
            } catch (SQLException ex) {
                if (transactional) {
                    try {
                        conn.rollback();
                    } catch (SQLException rollbackEx) {
                        ex.addSuppressed(rollbackEx);
                    }
                }
                throw new DaoException("Failed executing SQL script " + resourcePath + ": " + ex.getMessage(), ex);
            } finally {
                if (transactional) {
                    try {
                        conn.setAutoCommit(previousAutoCommit);
                    } catch (SQLException ignored) {
                        // Closing connection.
                    }
                }
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed opening connection for SQL script " + resourcePath, ex);
        }
    }

    private String loadResource(String resourcePath) {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new DaoException("SQL resource not found on classpath: " + resourcePath);
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (!trimmed.startsWith("--")) {
                        sb.append(line).append('\n');
                    }
                }
            }
            return sb.toString();
        } catch (IOException ex) {
            throw new DaoException("Failed reading SQL resource: " + resourcePath, ex);
        }
    }

    /**
     * Splits SQL text on semicolons while ignoring semicolons inside single-quoted string literals.
     */
    static List<String> parseSqlStatements(String sqlText) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuotes = false;

        for (int i = 0; i < sqlText.length(); i++) {
            char c = sqlText.charAt(i);
            if (c == '\'' && (i == 0 || sqlText.charAt(i - 1) != '\\')) {
                inSingleQuotes = !inSingleQuotes;
                current.append(c);
            } else if (c == ';' && !inSingleQuotes) {
                String stmt = current.toString().trim();
                if (!stmt.isEmpty()) {
                    statements.add(stmt);
                }
                current.setLength(0);
            } else {
                current.append(c);
            }
        }

        String trailing = current.toString().trim();
        if (!trailing.isEmpty()) {
            statements.add(trailing);
        }
        return statements;
    }

    public record InitResult(boolean schemaApplied, boolean seedApplied) {
    }
}
