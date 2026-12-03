package com.chemchain.dao;

import com.chemchain.model.Facility;

import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for {@link Facility} entities.
 */
public interface FacilityDao {

    Facility create(Facility facility);

    Optional<Facility> findById(long id);

    Optional<Facility> findByCode(String code);

    List<Facility> findAll();

    boolean update(Facility facility);

    /**
     * Deletes an unreferenced facility.
     * Throws {@link DaoException} if referenced by samples, custody events, or readings ({@code ON DELETE RESTRICT}).
     */
    boolean deleteById(long id);
}
