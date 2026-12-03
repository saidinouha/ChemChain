-- ChemChain Demonstration Seed Data (Stage 2)
USE chemchain;

-- Facilities
INSERT INTO facilities (id, code, name, facility_type, location, contact_email)
VALUES
    (1, 'FAC-SYN-01', 'Paris Synthesis Laboratory',      'SYNTHESIS_LAB', 'Paris, France',     'synthesis@chemchain.local'),
    (2, 'FAC-STR-01', 'Lyon Cryogenic Storage Vault',    'STORAGE_VAULT', 'Lyon, France',      'storage@chemchain.local'),
    (3, 'FAC-TST-01', 'Central Analytical Testing Lab',  'TESTING_LAB',   'Lyon, France',      'qa-lab@chemchain.local'),
    (4, 'FAC-TRN-01', 'Marseille Cold-Chain Transit Hub','TRANSIT_HUB',   'Marseille, France', 'logistics@chemchain.local');

-- Chemical Samples
INSERT INTO chemical_samples (
    id, sample_code, chemical_name, cas_number, batch_number, hazard_class,
    quantity, unit, min_temp_c, max_temp_c, max_humidity_pct, current_facility_id, status
) VALUES
    (1, 'CHM-2026-0001', 'Anhydrous Acetone',          '67-64-1',   'BATCH-AC-101', 'FLAMMABLE',  500.00, 'mL', 15.00, 25.00, 50.00, 2, 'IN_STORAGE'),
    (2, 'CHM-2026-0002', 'Potassium Cyanide Solution', '151-50-8',  'BATCH-KC-204', 'TOXIC',      250.00, 'mL',  2.00,  8.00, 45.00, 4, 'IN_TRANSIT'),
    (3, 'CHM-2026-0003', 'Hydrogen Peroxide 30%',      '7722-84-1', 'BATCH-HP-309', 'OXIDIZER',  1000.00, 'mL',  2.00, 10.00, 55.00, 3, 'COMPROMISED'),
    (4, 'CHM-2026-0004', 'Sulfuric Acid 98%',          '7664-93-9', 'BATCH-SA-412', 'CORROSIVE',  750.00, 'mL', 10.00, 22.00, 40.00, 2, 'QUARANTINED');

-- Custody Events (complete traceability history)
INSERT INTO custody_events (
    id, sample_id, from_facility_id, to_facility_id, handler_name,
    action_type, seal_number, seal_intact, notes, event_timestamp
) VALUES
    (1, 1, NULL, 1, 'Dr. Alice Moreau',   'REGISTERED',  'SEAL-9001', TRUE,  'Initial batch synthesis registration',        '2026-11-28 09:00:00'),
    (2, 1, 1,    2, 'Marc Lefevre',       'TRANSFERRED', 'SEAL-9001', TRUE,  'Transferred to climate-controlled vault',     '2026-11-28 14:30:00'),
    (3, 2, NULL, 1, 'Dr. Alice Moreau',   'REGISTERED',  'SEAL-9002', TRUE,  'Toxic reagent prepared for analytical QA',    '2026-11-29 08:15:00'),
    (4, 2, 1,    4, 'Nadia Benali',       'DISPATCHED',  'SEAL-9002', TRUE,  'Dispatched via cold-chain carrier',           '2026-11-29 11:00:00'),
    (5, 3, NULL, 1, 'Dr. Karim Haddad',   'REGISTERED',  'SEAL-9003', TRUE,  'Oxidizer sample logged',                      '2026-11-30 10:00:00'),
    (6, 3, 1,    3, 'Nadia Benali',       'RECEIVED',    'SEAL-9003', FALSE, 'Tamper-evident cap showed broken seal on arrival', '2026-11-30 16:45:00'),
    (7, 4, NULL, 2, 'Dr. Claire Dupont',  'QUARANTINED', 'SEAL-9004', TRUE,  'Held in quarantine after humidity warning',   '2026-12-01 13:20:00');

-- Integrity Readings (normal + abnormal)
INSERT INTO integrity_readings (
    id, sample_id, facility_id, sensor_id, temperature_c, humidity_pct,
    seal_intact, integrity_status, recorded_at
) VALUES
    (1, 1, 2, 'SIM-VAULT-T01', 19.50, 38.00, TRUE,  'OK',      '2026-11-28 15:00:00'),
    (2, 2, 4, 'SIM-TRUCK-T04',  5.20, 41.00, TRUE,  'OK',      '2026-11-29 12:30:00'),
    (3, 3, 1, 'SIM-LAB-T02',    6.40, 44.00, TRUE,  'OK',      '2026-11-30 10:30:00'),
    (4, 3, 3, 'SIM-LAB-T07',   18.90, 52.00, FALSE, 'BREACH',  '2026-11-30 16:50:00'),
    (5, 4, 2, 'MANUAL-QA-01',  18.00, 46.50, TRUE,  'BREACH',  '2026-12-01 12:40:00'),
    (6, 4, 2, 'SIM-VAULT-T02', 17.20, 35.00, TRUE,  'OK',      '2026-12-01 14:00:00');

-- Integrity Alerts
INSERT INTO integrity_alerts (
    id, sample_id, reading_id, custody_event_id, alert_type, severity,
    message, resolved, resolved_by, resolved_at, created_at
) VALUES
    (1, 3, 4, NULL, 'TEMPERATURE_EXCURSION', 'HIGH',
        'Temperature 18.90 C exceeded max threshold 10.00 C for sample CHM-2026-0003.',
        FALSE, NULL, NULL, '2026-11-30 16:50:05'),
    (2, 3, NULL, 6, 'SEAL_TAMPERED', 'CRITICAL',
        'Tamper-evident seal SEAL-9003 reported broken upon arrival at FAC-TST-01.',
        FALSE, NULL, NULL, '2026-11-30 16:45:10'),
    (3, 4, 5, NULL, 'HUMIDITY_EXCURSION', 'MEDIUM',
        'Humidity 46.50% exceeded max threshold 40.00%; sample moved to quarantine and stabilized.',
        TRUE, 'Dr. Claire Dupont', '2026-12-01 14:05:00', '2026-12-01 12:40:05');
