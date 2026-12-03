package com.chemchain.service;

import com.chemchain.dao.ChemicalSampleDao;
import com.chemchain.dao.CustodyEventDao;
import com.chemchain.dao.FacilityDao;
import com.chemchain.dao.IntegrityAlertDao;
import com.chemchain.dao.IntegrityReadingDao;
import com.chemchain.model.ChemicalSample;
import com.chemchain.model.CustodyEvent;
import com.chemchain.model.Facility;
import com.chemchain.model.IntegrityAlert;
import com.chemchain.model.IntegrityReading;
import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.model.enums.AlertType;
import com.chemchain.model.enums.FacilityType;
import com.chemchain.model.enums.HazardClass;
import com.chemchain.model.enums.SampleStatus;
import com.chemchain.service.exception.ConflictException;
import com.chemchain.service.exception.NotFoundException;
import com.chemchain.service.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceValidationUnitTest {

    @Test
    void facilityServiceValidatesFieldsAndDuplicateCodes() {
        Facility existing = validFacility(1L, "FAC-01");
        FacilityDao facilityDao = proxyDao(FacilityDao.class, (method, args) -> switch (method) {
            case "findByCode" -> "FAC-01".equals(args[0]) ? Optional.of(existing) : Optional.empty();
            case "findById" -> Long.valueOf(1L).equals(args[0]) ? Optional.of(existing) : Optional.empty();
            default -> throw new UnsupportedOperationException(method);
        });

        FacilityService service = new FacilityService(facilityDao);

        Facility blankName = validFacility(null, "FAC-02");
        blankName.setName("   ");
        assertThrows(ValidationException.class, () -> service.createFacility(blankName));

        Facility badEmail = validFacility(null, "FAC-02");
        badEmail.setContactEmail("not-an-email");
        assertThrows(ValidationException.class, () -> service.createFacility(badEmail));

        Facility duplicate = validFacility(null, "fac-01");
        assertThrows(ConflictException.class, () -> service.createFacility(duplicate));

        assertThrows(NotFoundException.class, () -> service.getFacilityById(999L));
    }

    @Test
    void sampleServiceValidatesFieldsAndMissingFacility() {
        Facility facility = validFacility(1L, "FAC-01");
        ChemicalSample existing = validSample(10L, "CHM-2026-0001", 1L);

        FacilityDao facilityDao = proxyDao(FacilityDao.class, (method, args) -> switch (method) {
            case "findById" -> Long.valueOf(1L).equals(args[0]) ? Optional.of(facility) : Optional.empty();
            default -> throw new UnsupportedOperationException(method);
        });
        ChemicalSampleDao sampleDao = proxyDao(ChemicalSampleDao.class, (method, args) -> switch (method) {
            case "findBySampleCode" -> "CHM-2026-0001".equals(args[0]) ? Optional.of(existing) : Optional.empty();
            case "findById" -> Long.valueOf(10L).equals(args[0]) ? Optional.of(existing) : Optional.empty();
            default -> throw new UnsupportedOperationException(method);
        });
        CustodyEventDao custodyDao = proxyDao(CustodyEventDao.class, (m, a) -> List.of());

        SampleService service = new SampleService(sampleDao, facilityDao, custodyDao, null);

        ChemicalSample badCas = validSample(null, "CHM-2026-0002", 1L);
        badCas.setCasNumber("BAD-CAS");
        assertThrows(ValidationException.class, () -> service.createSample(badCas));

        ChemicalSample badTempRange = validSample(null, "CHM-2026-0002", 1L);
        badTempRange.setMinTempC(new BigDecimal("30.00"));
        badTempRange.setMaxTempC(new BigDecimal("10.00"));
        assertThrows(ValidationException.class, () -> service.createSample(badTempRange));

        ChemicalSample badQuantity = validSample(null, "CHM-2026-0002", 1L);
        badQuantity.setQuantity(BigDecimal.ZERO);
        assertThrows(ValidationException.class, () -> service.createSample(badQuantity));

        ChemicalSample missingFacility = validSample(null, "CHM-2026-0002", 99L);
        assertThrows(NotFoundException.class, () -> service.createSample(missingFacility));

        ChemicalSample duplicateCode = validSample(null, "chm-2026-0001", 1L);
        assertThrows(ConflictException.class, () -> service.createSample(duplicateCode));
    }

    @Test
    void alertServiceValidatesResolutionAndRejectsDoubleResolution() {
        IntegrityAlert resolvedAlert = new IntegrityAlert();
        resolvedAlert.setId(5L);
        resolvedAlert.setSampleId(10L);
        resolvedAlert.setAlertType(AlertType.TEMPERATURE_EXCURSION);
        resolvedAlert.setSeverity(AlertSeverity.HIGH);
        resolvedAlert.setMessage("Temp high");
        resolvedAlert.setResolved(true);

        IntegrityAlertDao alertDao = proxyDao(IntegrityAlertDao.class, (method, args) -> switch (method) {
            case "findById" -> Long.valueOf(5L).equals(args[0]) ? Optional.of(resolvedAlert) : Optional.empty();
            default -> throw new UnsupportedOperationException(method);
        });
        ChemicalSampleDao sampleDao = proxyDao(ChemicalSampleDao.class, (m, a) -> Optional.empty());

        AlertService alertService = new AlertService(alertDao, sampleDao);

        assertThrows(ValidationException.class, () -> alertService.resolveAlert(5L, "  "));
        assertThrows(NotFoundException.class, () -> alertService.resolveAlert(404L, "QA Lead"));
        ConflictException ex = assertThrows(ConflictException.class, () -> alertService.resolveAlert(5L, "QA Lead"));
        assertTrue(ex.getMessage().contains("already resolved"));
    }

    @Test
    void readingValidationRejectsImpossibleHumidityAndMissingSample() {
        ChemicalSampleDao sampleDao = proxyDao(ChemicalSampleDao.class, (m, a) -> Optional.empty());
        FacilityDao facilityDao = proxyDao(FacilityDao.class, (m, a) -> Optional.empty());
        IntegrityReadingDao readingDao = proxyDao(IntegrityReadingDao.class, (m, a) -> null);
        IntegrityAlertDao alertDao = proxyDao(IntegrityAlertDao.class, (m, a) -> false);

        IntegrityMonitoringService monitoringService =
                new IntegrityMonitoringService(readingDao, alertDao, sampleDao, facilityDao, null);

        IntegrityReading badHumidity = new IntegrityReading();
        badHumidity.setSampleId(1L);
        badHumidity.setSensorId("SIM-1");
        badHumidity.setTemperatureC(new BigDecimal("20.00"));
        badHumidity.setHumidityPct(new BigDecimal("120.00"));
        badHumidity.setSealIntact(true);
        assertThrows(ValidationException.class, () -> monitoringService.recordReading(badHumidity));

        IntegrityReading missingSample = new IntegrityReading();
        missingSample.setSampleId(999L);
        missingSample.setSensorId("SIM-1");
        missingSample.setTemperatureC(new BigDecimal("20.00"));
        missingSample.setHumidityPct(new BigDecimal("45.00"));
        missingSample.setSealIntact(true);
        assertThrows(NotFoundException.class, () -> monitoringService.recordReading(missingSample));
    }

    private Facility validFacility(Long id, String code) {
        Facility f = new Facility();
        f.setId(id);
        f.setCode(code);
        f.setName("Test Lab");
        f.setFacilityType(FacilityType.TESTING_LAB);
        f.setLocation("Paris");
        f.setContactEmail("lab@chemchain.local");
        return f;
    }

    private ChemicalSample validSample(Long id, String code, Long facilityId) {
        ChemicalSample s = new ChemicalSample();
        s.setId(id);
        s.setSampleCode(code);
        s.setChemicalName("Acetone");
        s.setCasNumber("67-64-1");
        s.setBatchNumber("B-101");
        s.setHazardClass(HazardClass.FLAMMABLE);
        s.setQuantity(new BigDecimal("100.00"));
        s.setUnit("mL");
        s.setMinTempC(new BigDecimal("15.00"));
        s.setMaxTempC(new BigDecimal("25.00"));
        s.setMaxHumidityPct(new BigDecimal("50.00"));
        s.setCurrentFacilityId(facilityId);
        s.setStatus(SampleStatus.REGISTERED);
        return s;
    }

    @FunctionalInterface
    private interface MethodHandler {
        Object invoke(String methodName, Object[] args);
    }

    @SuppressWarnings("unchecked")
    private <T> T proxyDao(Class<T> iface, MethodHandler handler) {
        return (T) Proxy.newProxyInstance(
                iface.getClassLoader(),
                new Class<?>[]{iface},
                (proxy, method, args) -> handler.invoke(method.getName(), args == null ? new Object[0] : args));
    }
}
