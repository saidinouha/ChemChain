package com.chemchain.dao.jdbc;

import com.chemchain.dao.DaoException;
import com.chemchain.dao.IntegrityAlertDao;
import com.chemchain.model.IntegrityAlert;
import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link IntegrityAlertDao} backed by MySQL.
 */
public class JdbcIntegrityAlertDao implements IntegrityAlertDao {

    private static final String SELECT_COLUMNS =
            "SELECT id, sample_id, reading_id, custody_event_id, alert_type, severity, "
                    + "message, resolved, resolved_by, resolved_at, created_at "
                    + "FROM integrity_alerts";

    private final DataSource dataSource;

    public JdbcIntegrityAlertDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public IntegrityAlert create(IntegrityAlert alert) {
        try (Connection conn = dataSource.getConnection()) {
            return create(conn, alert);
        } catch (SQLException ex) {
            throw new DaoException("Failed to create integrity alert: " + ex.getMessage(), ex);
        }
    }

    @Override
    public IntegrityAlert create(Connection conn, IntegrityAlert alert) {
        String sql = "INSERT INTO integrity_alerts "
                + "(sample_id, reading_id, custody_event_id, alert_type, severity, "
                + "message, resolved, resolved_by, resolved_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, alert.getSampleId());
            JdbcHelper.setNullableLong(ps, 2, alert.getReadingId());
            JdbcHelper.setNullableLong(ps, 3, alert.getCustodyEventId());
            ps.setString(4, alert.getAlertType().name());
            ps.setString(5, alert.getSeverity().name());
            ps.setString(6, alert.getMessage());
            ps.setBoolean(7, alert.isResolved());
            ps.setString(8, alert.getResolvedBy());
            JdbcHelper.setTimestamp(ps, 9, alert.getResolvedAt());
            ps.executeUpdate();

            long id = extractGeneratedId(ps);
            return findById(conn, id)
                    .orElseThrow(() -> new DaoException("Created alert could not be reloaded: id=" + id));
        } catch (SQLException ex) {
            throw new DaoException("Failed to create integrity alert: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<IntegrityAlert> findById(long id) {
        try (Connection conn = dataSource.getConnection()) {
            return findById(conn, id);
        } catch (SQLException ex) {
            throw new DaoException("Failed to find integrity alert id=" + id, ex);
        }
    }

    @Override
    public List<IntegrityAlert> findBySampleId(long sampleId) {
        String sql = SELECT_COLUMNS + " WHERE sample_id = ? ORDER BY created_at DESC, id DESC";
        List<IntegrityAlert> alerts = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, sampleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    alerts.add(mapRow(rs));
                }
            }
            return alerts;
        } catch (SQLException ex) {
            throw new DaoException("Failed to load alerts for sample id=" + sampleId, ex);
        }
    }

    @Override
    public List<IntegrityAlert> findAll(Boolean resolvedFilter) {
        return findByFilters(null, null, resolvedFilter);
    }

    @Override
    public List<IntegrityAlert> findByFilters(AlertSeverity severity, AlertType alertType, Boolean resolvedFilter) {
        StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (severity != null) {
            sql.append(" AND severity = ?");
            params.add(severity.name());
        }
        if (alertType != null) {
            sql.append(" AND alert_type = ?");
            params.add(alertType.name());
        }
        if (resolvedFilter != null) {
            sql.append(" AND resolved = ?");
            params.add(resolvedFilter);
        }
        sql.append(" ORDER BY resolved ASC, created_at DESC, id DESC");

        List<IntegrityAlert> alerts = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object param = params.get(i);
                if (param instanceof Boolean boolVal) {
                    ps.setBoolean(i + 1, boolVal);
                } else {
                    ps.setString(i + 1, param.toString());
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    alerts.add(mapRow(rs));
                }
            }
            return alerts;
        } catch (SQLException ex) {
            throw new DaoException("Failed to filter integrity alerts", ex);
        }
    }

    @Override
    public boolean existsOpenAlert(Connection conn, long sampleId, AlertType alertType) {
        String sql = "SELECT 1 FROM integrity_alerts WHERE sample_id = ? AND alert_type = ? AND resolved = FALSE LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, sampleId);
            ps.setString(2, alertType.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed checking existing open alerts for sample id=" + sampleId, ex);
        }
    }

    @Override
    public boolean resolve(long alertId, String resolvedBy, LocalDateTime resolvedAt) {
        String sql = "UPDATE integrity_alerts SET resolved = TRUE, resolved_by = ?, resolved_at = ? WHERE id = ? AND resolved = FALSE";
        LocalDateTime effectiveResolvedAt = resolvedAt != null ? resolvedAt : LocalDateTime.now().withNano(0);
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, resolvedBy);
            JdbcHelper.setTimestamp(ps, 2, effectiveResolvedAt);
            ps.setLong(3, alertId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to resolve alert id=" + alertId, ex);
        }
    }

    private Optional<IntegrityAlert> findById(Connection conn, long id) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    private long extractGeneratedId(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getLong(1);
            }
            throw new DaoException("No generated key returned for alert insert");
        }
    }

    private IntegrityAlert mapRow(ResultSet rs) throws SQLException {
        IntegrityAlert alert = new IntegrityAlert();
        alert.setId(rs.getLong("id"));
        alert.setSampleId(rs.getLong("sample_id"));
        alert.setReadingId(JdbcHelper.getNullableLong(rs, "reading_id"));
        alert.setCustodyEventId(JdbcHelper.getNullableLong(rs, "custody_event_id"));
        alert.setAlertType(AlertType.valueOf(rs.getString("alert_type")));
        alert.setSeverity(AlertSeverity.valueOf(rs.getString("severity")));
        alert.setMessage(rs.getString("message"));
        alert.setResolved(rs.getBoolean("resolved"));
        alert.setResolvedBy(rs.getString("resolved_by"));
        alert.setResolvedAt(JdbcHelper.getLocalDateTime(rs, "resolved_at"));
        alert.setCreatedAt(JdbcHelper.getLocalDateTime(rs, "created_at"));
        return alert;
    }
}
