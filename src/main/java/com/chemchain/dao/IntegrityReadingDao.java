package com.chemchain.dao;

import com.chemchain.model.IntegrityReading;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for {@link IntegrityReading} telemetry records.
 * Telemetry history is append-only; deletion is intentionally omitted.
 */
public interface IntegrityReadingDao {

    IntegrityReading create(IntegrityReading reading);

    IntegrityReading create(Connection conn, IntegrityReading reading);

    Optional<IntegrityReading> findById(long id);

    List<IntegrityReading> findBySampleId(long sampleId);

    List<IntegrityReading> findAll();
}
