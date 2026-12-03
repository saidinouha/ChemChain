package com.chemchain.model;

import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;
import com.chemchain.model.enums.CustodyAction;
import com.chemchain.model.enums.FacilityType;
import com.chemchain.model.enums.HazardClass;
import com.chemchain.model.enums.IntegrityStatus;
import com.chemchain.model.enums.SampleStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainModelTest {

    @Test
    void buildsCoreEntitiesWithExpectedTypesAndRelationships() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 3, 19, 45);

        Facility lab = new Facility(1L, "FAC-SYN-01", "Paris Synthesis Lab",
                FacilityType.SYNTHESIS_LAB, "Paris", "lab@chemchain.local", now);
        assertEquals(FacilityType.SYNTHESIS_LAB, lab.getFacilityType());

        ChemicalSample sample = new ChemicalSample();
        sample.setId(10L);
        sample.setSampleCode("CHM-2026-0001");
        sample.setChemicalName("Hydrogen Peroxide 30%");
        sample.setCasNumber("7722-84-1");
        sample.setBatchNumber("BATCH-HP-309");
        sample.setHazardClass(HazardClass.OXIDIZER);
        sample.setQuantity(new BigDecimal("1000.00"));
        sample.setUnit("mL");
        sample.setMinTempC(new BigDecimal("2.00"));
        sample.setMaxTempC(new BigDecimal("10.00"));
        sample.setMaxHumidityPct(new BigDecimal("55.00"));
        sample.setCurrentFacilityId(lab.getId());
        sample.setStatus(SampleStatus.REGISTERED);
        sample.setCreatedAt(now);
        sample.setUpdatedAt(now);

        assertEquals(lab.getId(), sample.getCurrentFacilityId());
        assertEquals(SampleStatus.REGISTERED, sample.getStatus());

        CustodyEvent event = new CustodyEvent();
        event.setId(100L);
        event.setSampleId(sample.getId());
        event.setFromFacilityId(null);
        event.setToFacilityId(lab.getId());
        event.setHandlerName("Dr. Alice Moreau");
        event.setActionType(CustodyAction.REGISTERED);
        event.setSealNumber("SEAL-9003");
        event.setSealIntact(true);
        event.setEventTimestamp(now);

        assertEquals(sample.getId(), event.getSampleId());
        assertTrue(event.isSealIntact());

        IntegrityReading reading = new IntegrityReading();
        reading.setId(200L);
        reading.setSampleId(sample.getId());
        reading.setFacilityId(lab.getId());
        reading.setSensorId("SIM-LAB-01");
        reading.setTemperatureC(new BigDecimal("18.90"));
        reading.setHumidityPct(new BigDecimal("52.00"));
        reading.setSealIntact(false);
        reading.setIntegrityStatus(IntegrityStatus.BREACH);
        reading.setRecordedAt(now);

        assertFalse(reading.isSealIntact());
        assertEquals(IntegrityStatus.BREACH, reading.getIntegrityStatus());

        IntegrityAlert alert = new IntegrityAlert();
        alert.setId(300L);
        alert.setSampleId(sample.getId());
        alert.setReadingId(reading.getId());
        alert.setAlertType(AlertType.TEMPERATURE_EXCURSION);
        alert.setSeverity(AlertSeverity.HIGH);
        alert.setMessage("Temperature exceeded 10.00 C");
        alert.setResolved(false);
        alert.setCreatedAt(now);

        assertEquals(reading.getId(), alert.getReadingId());
        assertFalse(alert.isResolved());
    }
}
