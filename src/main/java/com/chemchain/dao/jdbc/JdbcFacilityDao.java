package com.chemchain.dao.jdbc;

import com.chemchain.dao.DaoException;
import com.chemchain.dao.FacilityDao;
import com.chemchain.model.Facility;
import com.chemchain.model.enums.FacilityType;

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
 * JDBC implementation of {@link FacilityDao} backed by MySQL.
 */
public class JdbcFacilityDao implements FacilityDao {

    private static final String SELECT_COLUMNS =
            "SELECT id, code, name, facility_type, location, contact_email, created_at FROM facilities";

    private final DataSource dataSource;

    public JdbcFacilityDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Facility create(Facility facility) {
        String sql = "INSERT INTO facilities (code, name, facility_type, location, contact_email) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, facility.getCode());
            ps.setString(2, facility.getName());
            ps.setString(3, facility.getFacilityType().name());
            ps.setString(4, facility.getLocation());
            ps.setString(5, facility.getContactEmail());
            ps.executeUpdate();

            long id = extractGeneratedId(ps);
            return findById(conn, id)
                    .orElseThrow(() -> new DaoException("Created facility could not be reloaded: id=" + id));
        } catch (SQLException ex) {
            throw new DaoException("Failed to create facility " + facility.getCode() + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Facility> findById(long id) {
        try (Connection conn = dataSource.getConnection()) {
            return findById(conn, id);
        } catch (SQLException ex) {
            throw new DaoException("Failed to find facility id=" + id, ex);
        }
    }

    @Override
    public Optional<Facility> findByCode(String code) {
        String sql = SELECT_COLUMNS + " WHERE code = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to find facility code=" + code, ex);
        }
    }

    @Override
    public List<Facility> findAll() {
        String sql = SELECT_COLUMNS + " ORDER BY id ASC";
        List<Facility> facilities = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                facilities.add(mapRow(rs));
            }
            return facilities;
        } catch (SQLException ex) {
            throw new DaoException("Failed to list facilities", ex);
        }
    }

    @Override
    public boolean update(Facility facility) {
        String sql = "UPDATE facilities SET code = ?, name = ?, facility_type = ?, location = ?, contact_email = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, facility.getCode());
            ps.setString(2, facility.getName());
            ps.setString(3, facility.getFacilityType().name());
            ps.setString(4, facility.getLocation());
            ps.setString(5, facility.getContactEmail());
            ps.setLong(6, facility.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to update facility id=" + facility.getId() + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean deleteById(long id) {
        String sql = "DELETE FROM facilities WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Cannot delete facility id=" + id + ": " + ex.getMessage(), ex);
        }
    }

    private Optional<Facility> findById(Connection conn, long id) throws SQLException {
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
            throw new DaoException("No generated key returned for facility insert");
        }
    }

    private Facility mapRow(ResultSet rs) throws SQLException {
        Facility facility = new Facility();
        facility.setId(rs.getLong("id"));
        facility.setCode(rs.getString("code"));
        facility.setName(rs.getString("name"));
        facility.setFacilityType(FacilityType.valueOf(rs.getString("facility_type")));
        facility.setLocation(rs.getString("location"));
        facility.setContactEmail(rs.getString("contact_email"));
        facility.setCreatedAt(JdbcHelper.getLocalDateTime(rs, "created_at"));
        return facility;
    }
}
