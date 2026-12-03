package com.chemchain.dao.jdbc;

import com.chemchain.dao.DaoException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Coordinates atomic JDBC transactions across one or more DAO calls.
 */
public class TransactionManager {

    private final DataSource dataSource;

    public TransactionManager(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Executes work inside a single JDBC transaction, committing on success or rolling back on failure.
     */
    public <T> T executeInTransaction(SqlWork<T> work) {
        try (Connection conn = dataSource.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.execute(conn);
                conn.commit();
                return result;
            } catch (RuntimeException | SQLException ex) {
                rollbackQuietly(conn, ex);
                if (ex instanceof DaoException daoEx) {
                    throw daoEx;
                }
                if (ex instanceof SQLException sqlEx) {
                    throw new DaoException("Transaction failed: " + sqlEx.getMessage(), sqlEx);
                }
                throw (RuntimeException) ex;
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // Connection is closing in try-with-resources.
                }
            }
        } catch (SQLException ex) {
            throw new DaoException("Could not open database connection for transaction", ex);
        }
    }

    /**
     * Executes void work inside a single JDBC transaction.
     */
    public void runInTransaction(SqlVoidWork work) {
        executeInTransaction(conn -> {
            work.execute(conn);
            return null;
        });
    }

    private void rollbackQuietly(Connection conn, Exception cause) {
        try {
            conn.rollback();
        } catch (SQLException rollbackEx) {
            cause.addSuppressed(rollbackEx);
        }
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection conn) throws SQLException;
    }

    @FunctionalInterface
    public interface SqlVoidWork {
        void execute(Connection conn) throws SQLException;
    }
}
