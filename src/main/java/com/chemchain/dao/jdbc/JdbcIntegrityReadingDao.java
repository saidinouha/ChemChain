package com.chemchain.dao.jdbc;

import com.chemchain.dao.DaoException;
import com.chemchain.dao.IntegrityReadingDao;
import com.chemchain.model.IntegrityReading;
import com.chemchain.model.enums.IntegrityStatus;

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
 * JDBC implementation of {@link IntegrityReadingDao} backed by MySQL.
 */
public class JdbcIntegrityReadingDao implements IntegrityReadingDao {

    private static final String SELECT_COLUMNS =
            "SELECT id, sample_id, facility_id, sensor_id, temperature_c, humidity_pct, "
                    + "seal_intact, integrity_status, recorded_at "
                    + "FROM integrity_readings";

    private final DataSource dataSource;

    public JdbcIntegrityReadingDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public IntegrityReading create(IntegrityReading reading) {
        try (Connection conn = dataSource.getConnection()) {
            return create(conn, reading);
        } catch (SQLException ex) {
            throw new DaoException("Failed to record integrity reading: " + ex.getMessage(), ex);
        }
    }

    @Override
    public IntegrityReading create(Connection conn, IntegrityReading reading) {
        String sql = "INSERT INTO integrity_readings "
                + "(sample_id, facility_id, sensor_id, temperature_c, humidity_pct, "
                + "seal_intact, integrity_status, recorded_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        LocalDateTime recordedAt = reading.getRecordedAt() != null
                ? reading.getRecordedAt()
                : LocalDateTime.now().withNano(0);

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, reading.getSampleId());
            JdbcHelper.setNullableLong(ps, 2, reading.getFacilityId());
            ps.setString(3, reading.getSensorId());
            ps.setBigDecimal(4, reading.getTemperatureC());
            ps.setBigDecimal(5, reading.getHumidityPct());
            ps.setBoolean(6, reading.isSealIntact());
            ps.setString(7, reading.getIntegrityStatus().name());
            JdbcHelper.setTimestamp(ps, 8, recordedAt);
            ps.executeUpdate();

            long id = extractGeneratedId(ps);
            return findById(conn, id)
                    .orElseThrow(() -> new DaoException("Created reading could not be reloaded: id=" + id));
        } catch (SQLException ex) {
            throw new DaoException("Failed to record integrity reading: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<IntegrityReading> findById(long id) {
        try (Connection conn = dataSource.getConnection()) {
            return findById(conn, id);
        } catch (SQLException ex) {
            throw new DaoException("Failed to find integrity reading id=" + id, ex);
        }
    }

    @Override
    public List<IntegrityReading> findBySampleId(long sampleId) {
        String sql = SELECT_COLUMNS + " WHERE sample_id = ? ORDER BY recorded_at DESC, id DESC";
        List<IntegrityReading> readings = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, sampleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    readings.add(mapRow(rs));
                }
            }
            return readings;
        } catch (SQLException ex) {
            throw new DaoException("Failed to load readings for sample id=" + sampleId, ex);
        }
    }

    @Override
    public List<IntegrityReading> findAll() {
        String sql = SELECT_COLUMNS + " ORDER BY recorded_at DESC, id DESC";
        List<IntegrityReading> readings = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                readings.add(mapRow(rs));
            }
            return readings;
        } catch (SQLException ex) {
            throw new DaoException("Failed to list integrity readings", ex);
        }
    }

    private Optional<IntegrityReading> findById(Connection conn, long id) throws SQLException {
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
            throw new DaoException("No generated key returned for integrity reading insert");
        }
    }

    private IntegrityReading mapRow(ResultSet rs) throws SQLException {
        IntegrityReading reading = new IntegrityReading();
        reading.setId(rs.getLong("id"));
        reading.setSampleId(rs.getLong("sample_id"));
        reading.setFacilityId(JdbcHelper.getNullableLong(rs, "facility_id"));
        reading.setSensorId(rs.getString("sensor_id"));
        reading.setTemperatureC(rs.getBigDecimal("temperature_c"));
        reading.setHumidityPct(rs.getBigDecimal("humidity_pct"));
        reading.setSealIntact(rs.getBoolean("seal_intact"));
        reading.setIntegrityStatus(IntegrityStatus.valueOf(rs.getString("integrity_status")));
        reading.setRecordedAt(JdbcHelper.getLocalDateTime(rs, "recorded_at"));
        return reading;
    }
}
