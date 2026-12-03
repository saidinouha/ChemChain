package com.chemchain.dao.jdbc;

import com.chemchain.dao.CustodyEventDao;
import com.chemchain.dao.DaoException;
import com.chemchain.model.CustodyEvent;
import com.chemchain.model.enums.CustodyAction;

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
 * JDBC implementation of {@link CustodyEventDao} backed by MySQL.
 */
public class JdbcCustodyEventDao implements CustodyEventDao {

    private static final String SELECT_COLUMNS =
            "SELECT id, sample_id, from_facility_id, to_facility_id, handler_name, "
                    + "action_type, seal_number, seal_intact, notes, event_timestamp "
                    + "FROM custody_events";

    private final DataSource dataSource;

    public JdbcCustodyEventDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public CustodyEvent create(CustodyEvent event) {
        try (Connection conn = dataSource.getConnection()) {
            return create(conn, event);
        } catch (SQLException ex) {
            throw new DaoException("Failed to record custody event: " + ex.getMessage(), ex);
        }
    }

    @Override
    public CustodyEvent create(Connection conn, CustodyEvent event) {
        String sql = "INSERT INTO custody_events "
                + "(sample_id, from_facility_id, to_facility_id, handler_name, "
                + "action_type, seal_number, seal_intact, notes, event_timestamp) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        LocalDateTime eventTime = event.getEventTimestamp() != null
                ? event.getEventTimestamp()
                : LocalDateTime.now().withNano(0);

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, event.getSampleId());
            JdbcHelper.setNullableLong(ps, 2, event.getFromFacilityId());
            ps.setLong(3, event.getToFacilityId());
            ps.setString(4, event.getHandlerName());
            ps.setString(5, event.getActionType().name());
            ps.setString(6, event.getSealNumber());
            ps.setBoolean(7, event.isSealIntact());
            ps.setString(8, event.getNotes());
            JdbcHelper.setTimestamp(ps, 9, eventTime);
            ps.executeUpdate();

            long id = extractGeneratedId(ps);
            return findById(conn, id)
                    .orElseThrow(() -> new DaoException("Created custody event could not be reloaded: id=" + id));
        } catch (SQLException ex) {
            throw new DaoException("Failed to record custody event: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<CustodyEvent> findById(long id) {
        try (Connection conn = dataSource.getConnection()) {
            return findById(conn, id);
        } catch (SQLException ex) {
            throw new DaoException("Failed to find custody event id=" + id, ex);
        }
    }

    @Override
    public List<CustodyEvent> findBySampleId(long sampleId) {
        String sql = SELECT_COLUMNS + " WHERE sample_id = ? ORDER BY event_timestamp ASC, id ASC";
        List<CustodyEvent> events = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, sampleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    events.add(mapRow(rs));
                }
            }
            return events;
        } catch (SQLException ex) {
            throw new DaoException("Failed to load custody events for sample id=" + sampleId, ex);
        }
    }

    @Override
    public List<CustodyEvent> findAll() {
        String sql = SELECT_COLUMNS + " ORDER BY event_timestamp ASC, id ASC";
        List<CustodyEvent> events = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                events.add(mapRow(rs));
            }
            return events;
        } catch (SQLException ex) {
            throw new DaoException("Failed to list custody events", ex);
        }
    }

    private Optional<CustodyEvent> findById(Connection conn, long id) throws SQLException {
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
            throw new DaoException("No generated key returned for custody event insert");
        }
    }

    private CustodyEvent mapRow(ResultSet rs) throws SQLException {
        CustodyEvent event = new CustodyEvent();
        event.setId(rs.getLong("id"));
        event.setSampleId(rs.getLong("sample_id"));
        event.setFromFacilityId(JdbcHelper.getNullableLong(rs, "from_facility_id"));
        event.setToFacilityId(rs.getLong("to_facility_id"));
        event.setHandlerName(rs.getString("handler_name"));
        event.setActionType(CustodyAction.valueOf(rs.getString("action_type")));
        event.setSealNumber(rs.getString("seal_number"));
        event.setSealIntact(rs.getBoolean("seal_intact"));
        event.setNotes(rs.getString("notes"));
        event.setEventTimestamp(JdbcHelper.getLocalDateTime(rs, "event_timestamp"));
        return event;
    }
}
