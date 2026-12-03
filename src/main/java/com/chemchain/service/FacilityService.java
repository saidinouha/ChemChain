package com.chemchain.service;

import com.chemchain.dao.DaoException;
import com.chemchain.dao.FacilityDao;
import com.chemchain.model.Facility;
import com.chemchain.service.exception.ConflictException;
import com.chemchain.service.exception.NotFoundException;
import com.chemchain.service.exception.ValidationException;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Business service managing laboratories, storage vaults, and transit hubs.
 */
public class FacilityService {

    private static final Pattern FACILITY_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{3,32}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final FacilityDao facilityDao;

    public FacilityService(FacilityDao facilityDao) {
        this.facilityDao = facilityDao;
    }

    public List<Facility> getAllFacilities() {
        return facilityDao.findAll();
    }

    public Facility getFacilityById(long id) {
        return facilityDao.findById(id)
                .orElseThrow(() -> new NotFoundException("Facility not found: id=" + id));
    }

    public Facility getFacilityByCode(String code) {
        String normalizedCode = ValidationHelper.requireNonBlank(code, "Facility code", 32);
        return facilityDao.findByCode(normalizedCode)
                .orElseThrow(() -> new NotFoundException("Facility not found: code=" + normalizedCode));
    }

    public Facility createFacility(Facility facility) {
        validateAndNormalize(facility);

        if (facilityDao.findByCode(facility.getCode()).isPresent()) {
            throw new ConflictException("Facility code already exists: " + facility.getCode());
        }

        try {
            return facilityDao.create(facility);
        } catch (DaoException ex) {
            if (ex.isDuplicateKey()) {
                throw new ConflictException("Facility code already exists: " + facility.getCode(), ex);
            }
            throw ex;
        }
    }

    public Facility updateFacility(long id, Facility updated) {
        validateAndNormalize(updated);
        getFacilityById(id);

        Optional<Facility> existingByCode = facilityDao.findByCode(updated.getCode());
        if (existingByCode.isPresent() && !existingByCode.get().getId().equals(id)) {
            throw new ConflictException("Facility code already exists: " + updated.getCode());
        }

        updated.setId(id);
        try {
            boolean changed = facilityDao.update(updated);
            if (!changed) {
                throw new NotFoundException("Facility not found: id=" + id);
            }
            return getFacilityById(id);
        } catch (DaoException ex) {
            if (ex.isDuplicateKey()) {
                throw new ConflictException("Facility code already exists: " + updated.getCode(), ex);
            }
            throw ex;
        }
    }

    public void deleteFacility(long id) {
        getFacilityById(id);
        try {
            facilityDao.deleteById(id);
        } catch (DaoException ex) {
            if (ex.isForeignKeyViolation()) {
                throw new ConflictException(
                        "Cannot delete facility id=" + id + " because it is referenced by samples or custody history",
                        ex);
            }
            throw ex;
        }
    }

    private void validateAndNormalize(Facility facility) {
        ValidationHelper.requireNonNull(facility, "Facility");

        String code = ValidationHelper.requireNonBlank(facility.getCode(), "Facility code", 32).toUpperCase();
        if (!FACILITY_CODE_PATTERN.matcher(code).matches()) {
            throw new ValidationException(
                    "Facility code must be 3-32 characters using letters, digits, '-' or '_'");
        }
        facility.setCode(code);

        facility.setName(ValidationHelper.requireNonBlank(facility.getName(), "Facility name", 120));
        ValidationHelper.requireNonNull(facility.getFacilityType(), "Facility type");
        facility.setLocation(ValidationHelper.requireNonBlank(facility.getLocation(), "Location", 200));

        String email = ValidationHelper.requireNonBlank(facility.getContactEmail(), "Contact email", 120);
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ValidationException("Contact email must be a valid email address");
        }
        facility.setContactEmail(email);
    }
}
