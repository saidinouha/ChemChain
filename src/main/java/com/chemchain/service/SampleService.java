package com.chemchain.service;

import com.chemchain.dao.ChemicalSampleDao;
import com.chemchain.dao.CustodyEventDao;
import com.chemchain.dao.DaoException;
import com.chemchain.dao.FacilityDao;
import com.chemchain.dao.jdbc.TransactionManager;
import com.chemchain.model.ChemicalSample;
import com.chemchain.model.CustodyEvent;
import com.chemchain.model.enums.CustodyAction;
import com.chemchain.model.enums.HazardClass;
import com.chemchain.model.enums.SampleStatus;
import com.chemchain.service.exception.ConflictException;
import com.chemchain.service.exception.NotFoundException;
import com.chemchain.service.exception.ValidationException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Business service managing chemical sample lifecycle, validation, and CRUD operations.
 */
public class SampleService {

    private static final Pattern SAMPLE_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{4,40}$");
    private static final Pattern CAS_NUMBER_PATTERN = Pattern.compile("^\\d{2,7}-\\d{2}-\\d$");
    private static final Set<String> ALLOWED_UNITS = Set.of("mL", "L", "mg", "g", "kg", "mol");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final ChemicalSampleDao sampleDao;
    private final FacilityDao facilityDao;
    private final CustodyEventDao custodyEventDao;
    private final TransactionManager transactionManager;

    public SampleService(ChemicalSampleDao sampleDao,
                         FacilityDao facilityDao,
                         CustodyEventDao custodyEventDao,
                         TransactionManager transactionManager) {
        this.sampleDao = sampleDao;
        this.facilityDao = facilityDao;
        this.custodyEventDao = custodyEventDao;
        this.transactionManager = transactionManager;
    }

    public ChemicalSample getSampleById(long id) {
        return sampleDao.findById(id)
                .orElseThrow(() -> new NotFoundException("Chemical sample not found: id=" + id));
    }

    public ChemicalSample getSampleByCode(String sampleCode) {
        String normalizedCode = ValidationHelper.requireNonBlank(sampleCode, "Sample code", 40);
        return sampleDao.findBySampleCode(normalizedCode)
                .orElseThrow(() -> new NotFoundException("Chemical sample not found: code=" + normalizedCode));
    }

    public List<ChemicalSample> listSamples(SampleStatus status,
                                            HazardClass hazardClass,
                                            Long facilityId,
                                            String searchTerm) {
        if (facilityId != null && facilityDao.findById(facilityId).isEmpty()) {
            throw new NotFoundException("Facility not found: id=" + facilityId);
        }
        return sampleDao.findByFilters(status, hazardClass, facilityId, searchTerm);
    }

    public ChemicalSample createSample(ChemicalSample sample) {
        validateAndNormalize(sample);
        ensureFacilityExists(sample.getCurrentFacilityId());

        if (sampleDao.findBySampleCode(sample.getSampleCode()).isPresent()) {
            throw new ConflictException("Sample code already exists: " + sample.getSampleCode());
        }
        if (sample.getStatus() == null) {
            sample.setStatus(SampleStatus.REGISTERED);
        }

        try {
            return sampleDao.create(sample);
        } catch (DaoException ex) {
            if (ex.isDuplicateKey()) {
                throw new ConflictException("Sample code already exists: " + sample.getSampleCode(), ex);
            }
            throw ex;
        }
    }

    /**
     * Atomically registers a new sample together with its initial {@code REGISTERED} custody event.
     */
    public ChemicalSample registerSample(ChemicalSample sample,
                                         String handlerName,
                                         String sealNumber,
                                         String notes) {
        validateAndNormalize(sample);
        String validHandler = ValidationHelper.requireNonBlank(handlerName, "Handler name", 100);
        String validSeal = ValidationHelper.requireNonBlank(sealNumber, "Seal number", 64);
        String validNotes = ValidationHelper.trimToMaxLength(notes, "Notes", 500);

        ensureFacilityExists(sample.getCurrentFacilityId());
        if (sampleDao.findBySampleCode(sample.getSampleCode()).isPresent()) {
            throw new ConflictException("Sample code already exists: " + sample.getSampleCode());
        }
        sample.setStatus(SampleStatus.REGISTERED);

        try {
            return transactionManager.executeInTransaction(conn -> {
                ChemicalSample created = sampleDao.create(conn, sample);

                CustodyEvent initialEvent = new CustodyEvent();
                initialEvent.setSampleId(created.getId());
                initialEvent.setFromFacilityId(null);
                initialEvent.setToFacilityId(created.getCurrentFacilityId());
                initialEvent.setHandlerName(validHandler);
                initialEvent.setActionType(CustodyAction.REGISTERED);
                initialEvent.setSealNumber(validSeal);
                initialEvent.setSealIntact(true);
                initialEvent.setNotes(validNotes != null ? validNotes : "Initial sample registration");
                custodyEventDao.create(conn, initialEvent);

                return created;
            });
        } catch (DaoException ex) {
            if (ex.isDuplicateKey()) {
                throw new ConflictException("Sample code already exists: " + sample.getSampleCode(), ex);
            }
            throw ex;
        }
    }

    public ChemicalSample updateSample(long id, ChemicalSample updated) {
        validateAndNormalize(updated);
        ChemicalSample existing = getSampleById(id);
        ensureFacilityExists(updated.getCurrentFacilityId());

        Optional<ChemicalSample> byCode = sampleDao.findBySampleCode(updated.getSampleCode());
        if (byCode.isPresent() && !byCode.get().getId().equals(id)) {
            throw new ConflictException("Sample code already exists: " + updated.getSampleCode());
        }

        if (updated.getStatus() == null) {
            updated.setStatus(existing.getStatus());
        }
        updated.setId(id);

        try {
            boolean changed = sampleDao.update(updated);
            if (!changed) {
                throw new NotFoundException("Chemical sample not found: id=" + id);
            }
            return getSampleById(id);
        } catch (DaoException ex) {
            if (ex.isDuplicateKey()) {
                throw new ConflictException("Sample code already exists: " + updated.getSampleCode(), ex);
            }
            throw ex;
        }
    }

    public void deleteSample(long id) {
        getSampleById(id);
        try {
            sampleDao.deleteById(id);
        } catch (DaoException ex) {
            if (ex.isForeignKeyViolation()) {
                throw new ConflictException(
                        "Cannot delete sample id=" + id + " because historical custody, reading, or alert records exist",
                        ex);
            }
            throw ex;
        }
    }

    private void ensureFacilityExists(long facilityId) {
        if (facilityDao.findById(facilityId).isEmpty()) {
            throw new NotFoundException("Referenced facility not found: id=" + facilityId);
        }
    }

    private void validateAndNormalize(ChemicalSample sample) {
        ValidationHelper.requireNonNull(sample, "Chemical sample");

        String code = ValidationHelper.requireNonBlank(sample.getSampleCode(), "Sample code", 40).toUpperCase();
        if (!SAMPLE_CODE_PATTERN.matcher(code).matches()) {
            throw new ValidationException(
                    "Sample code must be 4-40 characters using letters, digits, '-' or '_'");
        }
        sample.setSampleCode(code);

        sample.setChemicalName(ValidationHelper.requireNonBlank(sample.getChemicalName(), "Chemical name", 150));

        String cas = ValidationHelper.requireNonBlank(sample.getCasNumber(), "CAS number", 32);
        if (!CAS_NUMBER_PATTERN.matcher(cas).matches()) {
            throw new ValidationException("CAS number must match format NNNNNNN-NN-N (e.g., 67-64-1)");
        }
        sample.setCasNumber(cas);

        sample.setBatchNumber(ValidationHelper.requireNonBlank(sample.getBatchNumber(), "Batch number", 64));
        ValidationHelper.requireNonNull(sample.getHazardClass(), "Hazard class");

        BigDecimal quantity = ValidationHelper.requireNonNull(sample.getQuantity(), "Quantity");
        if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Quantity must be greater than zero");
        }

        String unit = ValidationHelper.requireNonBlank(sample.getUnit(), "Unit", 16);
        if (!ALLOWED_UNITS.contains(unit)) {
            throw new ValidationException("Unit must be one of " + ALLOWED_UNITS);
        }
        sample.setUnit(unit);

        BigDecimal minTemp = ValidationHelper.requireNonNull(sample.getMinTempC(), "Minimum temperature");
        BigDecimal maxTemp = ValidationHelper.requireNonNull(sample.getMaxTempC(), "Maximum temperature");
        if (minTemp.compareTo(maxTemp) > 0) {
            throw new ValidationException("Minimum temperature must not exceed maximum temperature");
        }

        BigDecimal maxHumidity = ValidationHelper.requireNonNull(sample.getMaxHumidityPct(), "Maximum humidity");
        if (maxHumidity.compareTo(BigDecimal.ZERO) < 0 || maxHumidity.compareTo(HUNDRED) > 0) {
            throw new ValidationException("Maximum humidity must be between 0 and 100");
        }

        ValidationHelper.requireNonNull(sample.getCurrentFacilityId(), "Current facility ID");
    }
}
