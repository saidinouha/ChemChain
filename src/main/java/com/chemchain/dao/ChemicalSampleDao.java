package com.chemchain.dao;

import com.chemchain.model.ChemicalSample;
import com.chemchain.model.enums.HazardClass;
import com.chemchain.model.enums.SampleStatus;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for {@link ChemicalSample} entities.
 */
public interface ChemicalSampleDao {

    ChemicalSample create(ChemicalSample sample);

    ChemicalSample create(Connection conn, ChemicalSample sample);

    Optional<ChemicalSample> findById(long id);

    Optional<ChemicalSample> findBySampleCode(String sampleCode);

    List<ChemicalSample> findAll();

    List<ChemicalSample> findByFilters(SampleStatus status, HazardClass hazardClass, Long facilityId, String searchTerm);

    boolean update(ChemicalSample sample);

    boolean updateLocationAndStatus(Connection conn, long sampleId, long currentFacilityId, SampleStatus status);

    boolean updateStatus(Connection conn, long sampleId, SampleStatus status);

    /**
     * Deletes a sample only if no historical custody events, readings, or alerts reference it.
     * Throws {@link DaoException} on {@code ON DELETE RESTRICT} violations to preserve audit history.
     */
    boolean deleteById(long id);
}
