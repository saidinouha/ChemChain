package com.chemchain.service;

import com.chemchain.dao.ChemicalSampleDao;
import com.chemchain.dao.CustodyEventDao;
import com.chemchain.dao.FacilityDao;
import com.chemchain.dao.IntegrityAlertDao;
import com.chemchain.dao.jdbc.TransactionManager;
import com.chemchain.model.ChemicalSample;
import com.chemchain.model.CustodyEvent;
import com.chemchain.model.Facility;
import com.chemchain.model.IntegrityAlert;
import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;
import com.chemchain.model.enums.CustodyAction;
import com.chemchain.model.enums.FacilityType;
import com.chemchain.model.enums.SampleStatus;
import com.chemchain.service.exception.ConflictException;
import com.chemchain.service.exception.NotFoundException;
import com.chemchain.service.exception.ValidationException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Business service managing append-only chain-of-custody events and atomic sample transfers.
 */
public class CustodyService {

    private final CustodyEventDao custodyEventDao;
    private final ChemicalSampleDao sampleDao;
    private final FacilityDao facilityDao;
    private final IntegrityAlertDao alertDao;
    private final TransactionManager transactionManager;

    public CustodyService(CustodyEventDao custodyEventDao,
                          ChemicalSampleDao sampleDao,
                          FacilityDao facilityDao,
                          IntegrityAlertDao alertDao,
                          TransactionManager transactionManager) {
        this.custodyEventDao = custodyEventDao;
        this.sampleDao = sampleDao;
        this.facilityDao = facilityDao;
        this.alertDao = alertDao;
        this.transactionManager = transactionManager;
    }

    public List<CustodyEvent> getCustodyHistory(long sampleId) {
        if (sampleDao.findById(sampleId).isEmpty()) {
            throw new NotFoundException("Chemical sample not found: id=" + sampleId);
        }
        return custodyEventDao.findBySampleId(sampleId);
    }

    public List<CustodyEvent> getCustodyHistoryBySampleCode(String sampleCode) {
        String normalizedCode = ValidationHelper.requireNonBlank(sampleCode, "Sample code", 40);
        ChemicalSample sample = sampleDao.findBySampleCode(normalizedCode)
                .orElseThrow(() -> new NotFoundException("Chemical sample not found: code=" + normalizedCode));
        return custodyEventDao.findBySampleId(sample.getId());
    }

    /**
     * Records a general custody event (for example, inspection, quarantine, or disposal)
     * and atomically updates the sample state when applicable.
     */
    public CustodyEvent recordCustodyEvent(CustodyEvent event) {
        ValidationHelper.requireNonNull(event, "Custody event");
        Long sampleId = ValidationHelper.requireNonNull(event.getSampleId(), "Sample ID");
        Long toFacilityId = ValidationHelper.requireNonNull(event.getToFacilityId(), "Destination facility ID");
        CustodyAction actionType = ValidationHelper.requireNonNull(event.getActionType(), "Action type");
        String handlerName = ValidationHelper.requireNonBlank(event.getHandlerName(), "Handler name", 100);
        String sealNumber = ValidationHelper.requireNonBlank(event.getSealNumber(), "Seal number", 64);
        String notes = ValidationHelper.trimToMaxLength(event.getNotes(), "Notes", 500);

        ChemicalSample sample = sampleDao.findById(sampleId)
                .orElseThrow(() -> new NotFoundException("Chemical sample not found: id=" + sampleId));
        Facility destination = facilityDao.findById(toFacilityId)
                .orElseThrow(() -> new NotFoundException("Destination facility not found: id=" + toFacilityId));
        if (event.getFromFacilityId() != null && facilityDao.findById(event.getFromFacilityId()).isEmpty()) {
            throw new NotFoundException("Source facility not found: id=" + event.getFromFacilityId());
        }
        if (sample.getStatus() == SampleStatus.DISPOSED) {
            throw new ConflictException("Disposed sample cannot accept new custody events: id=" + sampleId);
        }

        CustodyEvent normalized = new CustodyEvent();
        normalized.setSampleId(sampleId);
        normalized.setFromFacilityId(event.getFromFacilityId() != null
                ? event.getFromFacilityId()
                : sample.getCurrentFacilityId());
        normalized.setToFacilityId(toFacilityId);
        normalized.setHandlerName(handlerName);
        normalized.setActionType(actionType);
        normalized.setSealNumber(sealNumber);
        normalized.setSealIntact(event.isSealIntact());
        normalized.setNotes(notes);
        normalized.setEventTimestamp(event.getEventTimestamp() != null
                ? event.getEventTimestamp()
                : LocalDateTime.now().withNano(0));

        SampleStatus nextStatus = resolveNextStatus(sample, destination, actionType, normalized.isSealIntact());

        return transactionManager.executeInTransaction(conn -> {
            sampleDao.updateLocationAndStatus(conn, sampleId, toFacilityId, nextStatus);
            CustodyEvent saved = custodyEventDao.create(conn, normalized);
            createSealAlertIfTampered(conn, sample, saved, destination);
            return saved;
        });
    }

    /**
     * Atomically transfers a chemical sample to another facility, updating the sample location/status
     * and appending a custody event in a single transaction.
     */
    public CustodyEvent transferSample(long sampleId,
                                       long toFacilityId,
                                       String handlerName,
                                       String sealNumber,
                                       boolean sealIntact,
                                       String notes) {
        return transferSample(sampleId, toFacilityId, handlerName, CustodyAction.TRANSFERRED,
                sealNumber, sealIntact, notes);
    }

    public CustodyEvent transferSample(long sampleId,
                                       long toFacilityId,
                                       String handlerName,
                                       CustodyAction actionType,
                                       String sealNumber,
                                       boolean sealIntact,
                                       String notes) {
        ChemicalSample sample = sampleDao.findById(sampleId)
                .orElseThrow(() -> new NotFoundException("Chemical sample not found: id=" + sampleId));
        Facility destination = facilityDao.findById(toFacilityId)
                .orElseThrow(() -> new NotFoundException("Destination facility not found: id=" + toFacilityId));

        String validHandler = ValidationHelper.requireNonBlank(handlerName, "Handler name", 100);
        String validSeal = ValidationHelper.requireNonBlank(sealNumber, "Seal number", 64);
        String validNotes = ValidationHelper.trimToMaxLength(notes, "Notes", 500);
        CustodyAction effectiveAction = actionType != null ? actionType : CustodyAction.TRANSFERRED;

        if (sample.getStatus() == SampleStatus.DISPOSED) {
            throw new ConflictException("Cannot transfer a disposed sample: id=" + sampleId);
        }
        if (effectiveAction == CustodyAction.REGISTERED) {
            throw new ValidationException("Transfer action cannot be REGISTERED");
        }
        if (sample.getCurrentFacilityId().equals(toFacilityId)) {
            throw new ValidationException(
                    "Destination facility must differ from the sample's current facility (id=" + toFacilityId + ")");
        }

        CustodyEvent transferEvent = new CustodyEvent();
        transferEvent.setSampleId(sampleId);
        transferEvent.setFromFacilityId(sample.getCurrentFacilityId());
        transferEvent.setToFacilityId(toFacilityId);
        transferEvent.setHandlerName(validHandler);
        transferEvent.setActionType(effectiveAction);
        transferEvent.setSealNumber(validSeal);
        transferEvent.setSealIntact(sealIntact);
        transferEvent.setNotes(validNotes);
        transferEvent.setEventTimestamp(LocalDateTime.now().withNano(0));

        SampleStatus targetStatus = resolveNextStatus(sample, destination, effectiveAction, sealIntact);

        return transactionManager.executeInTransaction(conn -> {
            sampleDao.updateLocationAndStatus(conn, sampleId, toFacilityId, targetStatus);
            CustodyEvent savedEvent = custodyEventDao.create(conn, transferEvent);
            createSealAlertIfTampered(conn, sample, savedEvent, destination);
            return savedEvent;
        });
    }

    private SampleStatus resolveNextStatus(ChemicalSample currentSample,
                                           Facility destination,
                                           CustodyAction action,
                                           boolean sealIntact) {
        if (!sealIntact) {
            return SampleStatus.COMPROMISED;
        }
        return switch (action) {
            case DISPATCHED -> SampleStatus.IN_TRANSIT;
            case QUARANTINED -> SampleStatus.QUARANTINED;
            case DISPOSED -> SampleStatus.DISPOSED;
            case RECEIVED, TRANSFERRED -> destination.getFacilityType() == FacilityType.TRANSIT_HUB
                    ? SampleStatus.IN_TRANSIT
                    : (currentSample.getStatus() == SampleStatus.COMPROMISED
                            ? SampleStatus.COMPROMISED
                            : SampleStatus.IN_STORAGE);
            case INSPECTED, REGISTERED -> currentSample.getStatus();
        };
    }

    private void createSealAlertIfTampered(java.sql.Connection conn,
                                           ChemicalSample sample,
                                           CustodyEvent savedEvent,
                                           Facility destination) {
        if (savedEvent.isSealIntact()) {
            return;
        }
        if (alertDao.existsOpenAlert(conn, sample.getId(), AlertType.SEAL_TAMPERED)) {
            return;
        }
        IntegrityAlert alert = new IntegrityAlert();
        alert.setSampleId(sample.getId());
        alert.setCustodyEventId(savedEvent.getId());
        alert.setAlertType(AlertType.SEAL_TAMPERED);
        alert.setSeverity(AlertSeverity.CRITICAL);
        alert.setMessage("Tamper-evident seal " + savedEvent.getSealNumber()
                + " reported broken during " + savedEvent.getActionType()
                + " at " + destination.getCode() + ".");
        alert.setResolved(false);
        alertDao.create(conn, alert);
    }
}
