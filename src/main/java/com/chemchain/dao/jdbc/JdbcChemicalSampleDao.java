package com.chemchain.dao.jdbc;

import com.chemchain.dao.ChemicalSampleDao;
import com.chemchain.dao.DaoException;
import com.chemchain.model.ChemicalSample;
import com.chemchain.model.enums.HazardClass;
import com.chemchain.model.enums.SampleStatus;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link ChemicalSampleDao} backed by MySQL.
 */
public class JdbcChemicalSampleDao implements ChemicalSampleDao {

    private static final String SELECT_COLUMNS =
            "SELECT id, sample_code, chemical_name, cas_number, batch_number, hazard_class, "
                    + "quantity, unit, min_temp_c, max_temp_c, max_humidity_pct, "
                    + "current_facility_id, status, created_at, updated_at "
                    + "FROM chemical_samples";

    private final DataSource dataSource;

    public JdbcChemicalSampleDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public ChemicalSample create(ChemicalSample sample) {
        try (Connection conn = dataSource.getConnection()) {
            return create(conn, sample);
        } catch (SQLException ex) {
            throw new DaoException("Failed to create sample " + sample.getSampleCode() + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public ChemicalSample create(Connection conn, ChemicalSample sample) {
        String sql = "INSERT INTO chemical_samples "
                + "(sample_code, chemical_name, cas_number, batch_number, hazard_class, "
                + "quantity, unit, min_temp_c, max_temp_c, max_humidity_pct, current_facility_id, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, sample.getSampleCode());
            ps.setString(2, sample.getChemicalName());
            ps.setString(3, sample.getCasNumber());
            ps.setString(4, sample.getBatchNumber());
            ps.setString(5, sample.getHazardClass().name());
            ps.setBigDecimal(6, sample.getQuantity());
            ps.setString(7, sample.getUnit());
            ps.setBigDecimal(8, sample.getMinTempC());
            ps.setBigDecimal(9, sample.getMaxTempC());
            ps.setBigDecimal(10, sample.getMaxHumidityPct());
            ps.setLong(11, sample.getCurrentFacilityId());
            SampleStatus status = sample.getStatus() != null ? sample.getStatus() : SampleStatus.REGISTERED;
            ps.setString(12, status.name());
            ps.executeUpdate();

            long id = extractGeneratedId(ps);
            return findById(conn, id)
                    .orElseThrow(() -> new DaoException("Created sample could not be reloaded: id=" + id));
        } catch (SQLException ex) {
            throw new DaoException("Failed to create sample " + sample.getSampleCode() + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<ChemicalSample> findById(long id) {
        try (Connection conn = dataSource.getConnection()) {
            return findById(conn, id);
        } catch (SQLException ex) {
            throw new DaoException("Failed to find sample id=" + id, ex);
        }
    }

    @Override
    public Optional<ChemicalSample> findBySampleCode(String sampleCode) {
        String sql = SELECT_COLUMNS + " WHERE sample_code = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sampleCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to find sample code=" + sampleCode, ex);
        }
    }

    @Override
    public List<ChemicalSample> findAll() {
        String sql = SELECT_COLUMNS + " ORDER BY id ASC";
        List<ChemicalSample> samples = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                samples.add(mapRow(rs));
            }
            return samples;
        } catch (SQLException ex) {
            throw new DaoException("Failed to list samples", ex);
        }
    }

    @Override
    public List<ChemicalSample> findByFilters(SampleStatus status, HazardClass hazardClass, Long facilityId, String searchTerm) {
        StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status.name());
        }
        if (hazardClass != null) {
            sql.append(" AND hazard_class = ?");
            params.add(hazardClass.name());
        }
        if (facilityId != null) {
            sql.append(" AND current_facility_id = ?");
            params.add(facilityId);
        }
        if (searchTerm != null && !searchTerm.isBlank()) {
            sql.append(" AND (sample_code LIKE ? OR chemical_name LIKE ? OR cas_number LIKE ? OR batch_number LIKE ?)");
            String pattern = "%" + searchTerm.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY id ASC");

        List<ChemicalSample> samples = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object param = params.get(i);
                if (param instanceof Long longVal) {
                    ps.setLong(i + 1, longVal);
                } else {
                    ps.setString(i + 1, param.toString());
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    samples.add(mapRow(rs));
                }
            }
            return samples;
        } catch (SQLException ex) {
            throw new DaoException("Failed to filter samples", ex);
        }
    }

    @Override
    public boolean update(ChemicalSample sample) {
        String sql = "UPDATE chemical_samples SET "
                + "sample_code = ?, chemical_name = ?, cas_number = ?, batch_number = ?, "
                + "hazard_class = ?, quantity = ?, unit = ?, min_temp_c = ?, max_temp_c = ?, "
                + "max_humidity_pct = ?, current_facility_id = ?, status = ? "
                + "WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sample.getSampleCode());
            ps.setString(2, sample.getChemicalName());
            ps.setString(3, sample.getCasNumber());
            ps.setString(4, sample.getBatchNumber());
            ps.setString(5, sample.getHazardClass().name());
            ps.setBigDecimal(6, sample.getQuantity());
            ps.setString(7, sample.getUnit());
            ps.setBigDecimal(8, sample.getMinTempC());
            ps.setBigDecimal(9, sample.getMaxTempC());
            ps.setBigDecimal(10, sample.getMaxHumidityPct());
            ps.setLong(11, sample.getCurrentFacilityId());
            ps.setString(12, sample.getStatus().name());
            ps.setLong(13, sample.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to update sample id=" + sample.getId() + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean updateLocationAndStatus(Connection conn, long sampleId, long currentFacilityId, SampleStatus status) {
        String sql = "UPDATE chemical_samples SET current_facility_id = ?, status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, currentFacilityId);
            ps.setString(2, status.name());
            ps.setLong(3, sampleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to update location/status for sample id=" + sampleId, ex);
        }
    }

    @Override
    public boolean updateStatus(Connection conn, long sampleId, SampleStatus status) {
        String sql = "UPDATE chemical_samples SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, sampleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to update status for sample id=" + sampleId, ex);
        }
    }

    @Override
    public boolean deleteById(long id) {
        // Deliberately executes a direct delete without touching custody_events, readings, or alerts.
        // MySQL ON DELETE RESTRICT preserves historical custody and audit records.
        String sql = "DELETE FROM chemical_samples WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Cannot delete sample id=" + id + ": " + ex.getMessage(), ex);
        }
    }

    private Optional<ChemicalSample> findById(Connection conn, long id) throws SQLException {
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
            throw new DaoException("No generated key returned for sample insert");
        }
    }

    private ChemicalSample mapRow(ResultSet rs) throws SQLException {
        ChemicalSample sample = new ChemicalSample();
        sample.setId(rs.getLong("id"));
        sample.setSampleCode(rs.getString("sample_code"));
        sample.setChemicalName(rs.getString("chemical_name"));
        sample.setCasNumber(rs.getString("cas_number"));
        sample.setBatchNumber(rs.getString("batch_number"));
        sample.setHazardClass(HazardClass.valueOf(rs.getString("hazard_class")));
        sample.setQuantity(rs.getBigDecimal("quantity"));
        sample.setUnit(rs.getString("unit"));
        sample.setMinTempC(rs.getBigDecimal("min_temp_c"));
        sample.setMaxTempC(rs.getBigDecimal("max_temp_c"));
        sample.setMaxHumidityPct(rs.getBigDecimal("max_humidity_pct"));
        sample.setCurrentFacilityId(rs.getLong("current_facility_id"));
        sample.setStatus(SampleStatus.valueOf(rs.getString("status")));
        sample.setCreatedAt(JdbcHelper.getLocalDateTime(rs, "created_at"));
        sample.setUpdatedAt(JdbcHelper.getLocalDateTime(rs, "updated_at"));
        return sample;
    }
}
