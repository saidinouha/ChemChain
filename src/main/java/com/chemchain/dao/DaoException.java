package com.chemchain.dao;

import java.sql.SQLException;

/**
 * Unchecked exception wrapping JDBC and relational constraint errors from the DAO layer.
 */
public class DaoException extends RuntimeException {

    private final String sqlState;
    private final int errorCode;

    public DaoException(String message, Throwable cause) {
        super(message, cause);
        if (cause instanceof SQLException sqlEx) {
            this.sqlState = sqlEx.getSQLState();
            this.errorCode = sqlEx.getErrorCode();
        } else {
            this.sqlState = null;
            this.errorCode = 0;
        }
    }

    public DaoException(String message) {
        super(message);
        this.sqlState = null;
        this.errorCode = 0;
    }

    public String getSqlState() {
        return sqlState;
    }

    public int getErrorCode() {
        return errorCode;
    }

    /**
     * Returns {@code true} when MySQL rejected a delete/update due to a foreign-key constraint
     * (for example, {@code ON DELETE RESTRICT} protecting custody history).
     */
    public boolean isForeignKeyViolation() {
        return errorCode == 1451 || errorCode == 1452
                || (sqlState != null && sqlState.startsWith("23") && getMessage() != null
                && getMessage().toLowerCase().contains("foreign key"));
    }

    /**
     * Returns {@code true} when MySQL rejected an insert/update due to a unique key collision.
     */
    public boolean isDuplicateKey() {
        return errorCode == 1062;
    }
}
