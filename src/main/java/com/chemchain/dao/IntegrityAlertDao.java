package com.chemchain.dao;

import com.chemchain.model.IntegrityAlert;
import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for {@link IntegrityAlert} records.
 * Alerts can be created and resolved, preserving historical compliance records.
 */
public interface IntegrityAlertDao {

    IntegrityAlert create(IntegrityAlert alert);

    IntegrityAlert create(Connection conn, IntegrityAlert alert);

    Optional<IntegrityAlert> findById(long id);

    List<IntegrityAlert> findBySampleId(long sampleId);

    List<IntegrityAlert> findAll(Boolean resolvedFilter);

    List<IntegrityAlert> findByFilters(AlertSeverity severity, AlertType alertType, Boolean resolvedFilter);

    boolean existsOpenAlert(Connection conn, long sampleId, AlertType alertType);

    boolean resolve(long alertId, String resolvedBy, LocalDateTime resolvedAt);
}
