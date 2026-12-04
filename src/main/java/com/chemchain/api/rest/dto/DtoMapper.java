package com.chemchain.api.rest.dto;

import com.chemchain.model.ChemicalSample;
import com.chemchain.model.CustodyEvent;
import com.chemchain.model.Facility;
import com.chemchain.model.IntegrityAlert;
import com.chemchain.model.IntegrityReading;
import com.chemchain.service.exception.ValidationException;

/**
 * Converts between domain entities and REST DTO payloads.
 */
public final class DtoMapper {

    private DtoMapper() {
    }

    public static FacilityDto toFacilityDto(Facility entity) {
        FacilityDto dto = new FacilityDto();
        dto.setId(entity.getId());
        dto.setCode(entity.getCode());
        dto.setName(entity.getName());
        dto.setFacilityType(entity.getFacilityType());
        dto.setLocation(entity.getLocation());
        dto.setContactEmail(entity.getContactEmail());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    public static Facility toFacilityEntity(FacilityDto dto) {
        if (dto == null) {
            throw new ValidationException("Facility request body is required");
        }
        Facility entity = new Facility();
        entity.setCode(dto.getCode());
        entity.setName(dto.getName());
        entity.setFacilityType(dto.getFacilityType());
        entity.setLocation(dto.getLocation());
        entity.setContactEmail(dto.getContactEmail());
        return entity;
    }

    public static SampleResponse toSampleResponse(ChemicalSample entity) {
        SampleResponse dto = new SampleResponse();
        dto.setId(entity.getId());
        dto.setSampleCode(entity.getSampleCode());
        dto.setChemicalName(entity.getChemicalName());
        dto.setCasNumber(entity.getCasNumber());
        dto.setBatchNumber(entity.getBatchNumber());
        dto.setHazardClass(entity.getHazardClass());
        dto.setQuantity(entity.getQuantity());
        dto.setUnit(entity.getUnit());
        dto.setMinTempC(entity.getMinTempC());
        dto.setMaxTempC(entity.getMaxTempC());
        dto.setMaxHumidityPct(entity.getMaxHumidityPct());
        dto.setCurrentFacilityId(entity.getCurrentFacilityId());
        dto.setStatus(entity.getStatus());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        return dto;
    }

    public static ChemicalSample toSampleEntity(SampleRequest req) {
        if (req == null) {
            throw new ValidationException("Sample request body is required");
        }
        ChemicalSample entity = new ChemicalSample();
        entity.setSampleCode(req.getSampleCode());
        entity.setChemicalName(req.getChemicalName());
        entity.setCasNumber(req.getCasNumber());
        entity.setBatchNumber(req.getBatchNumber());
        entity.setHazardClass(req.getHazardClass());
        entity.setQuantity(req.getQuantity());
        entity.setUnit(req.getUnit());
        entity.setMinTempC(req.getMinTempC());
        entity.setMaxTempC(req.getMaxTempC());
        entity.setMaxHumidityPct(req.getMaxHumidityPct());
        entity.setCurrentFacilityId(req.getCurrentFacilityId());
        entity.setStatus(req.getStatus());
        return entity;
    }

    public static CustodyEventResponse toCustodyEventResponse(CustodyEvent entity) {
        CustodyEventResponse dto = new CustodyEventResponse();
        dto.setId(entity.getId());
        dto.setSampleId(entity.getSampleId());
        dto.setFromFacilityId(entity.getFromFacilityId());
        dto.setToFacilityId(entity.getToFacilityId());
        dto.setHandlerName(entity.getHandlerName());
        dto.setActionType(entity.getActionType());
        dto.setSealNumber(entity.getSealNumber());
        dto.setSealIntact(entity.isSealIntact());
        dto.setNotes(entity.getNotes());
        dto.setEventTimestamp(entity.getEventTimestamp());
        return dto;
    }

    public static IntegrityReading toReadingEntity(ReadingRequest req) {
        if (req == null) {
            throw new ValidationException("Reading request body is required");
        }
        if (req.getSealIntact() == null) {
            throw new ValidationException("sealIntact is required");
        }
        IntegrityReading entity = new IntegrityReading();
        entity.setSampleId(req.getSampleId());
        entity.setFacilityId(req.getFacilityId());
        entity.setSensorId(req.getSensorId());
        entity.setTemperatureC(req.getTemperatureC());
        entity.setHumidityPct(req.getHumidityPct());
        entity.setSealIntact(req.getSealIntact());
        return entity;
    }

    public static ReadingResponse toReadingResponse(IntegrityReading entity) {
        ReadingResponse dto = new ReadingResponse();
        dto.setId(entity.getId());
        dto.setSampleId(entity.getSampleId());
        dto.setFacilityId(entity.getFacilityId());
        dto.setSensorId(entity.getSensorId());
        dto.setTemperatureC(entity.getTemperatureC());
        dto.setHumidityPct(entity.getHumidityPct());
        dto.setSealIntact(entity.isSealIntact());
        dto.setIntegrityStatus(entity.getIntegrityStatus());
        dto.setRecordedAt(entity.getRecordedAt());
        return dto;
    }

    public static AlertResponse toAlertResponse(IntegrityAlert entity) {
        AlertResponse dto = new AlertResponse();
        dto.setId(entity.getId());
        dto.setSampleId(entity.getSampleId());
        dto.setReadingId(entity.getReadingId());
        dto.setCustodyEventId(entity.getCustodyEventId());
        dto.setAlertType(entity.getAlertType());
        dto.setSeverity(entity.getSeverity());
        dto.setMessage(entity.getMessage());
        dto.setResolved(entity.isResolved());
        dto.setResolvedBy(entity.getResolvedBy());
        dto.setResolvedAt(entity.getResolvedAt());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
