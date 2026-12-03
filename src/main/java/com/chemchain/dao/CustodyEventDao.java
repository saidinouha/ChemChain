package com.chemchain.dao;

import com.chemchain.model.CustodyEvent;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for {@link CustodyEvent} audit records.
 * Custody history is append-only; deletion is intentionally omitted.
 */
public interface CustodyEventDao {

    CustodyEvent create(CustodyEvent event);

    CustodyEvent create(Connection conn, CustodyEvent event);

    Optional<CustodyEvent> findById(long id);

    List<CustodyEvent> findBySampleId(long sampleId);

    List<CustodyEvent> findAll();
}
