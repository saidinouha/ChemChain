-- ChemChain MySQL Database Schema (Stage 2)
-- Compatible with MySQL 8.x
-- Preserves full chain-of-custody and integrity audit history using ON DELETE RESTRICT.

CREATE DATABASE IF NOT EXISTS chemchain
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE chemchain;

-- 1. Facilities (synthesis labs, testing labs, storage vaults, transit hubs)
CREATE TABLE IF NOT EXISTS facilities (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    code          VARCHAR(32)  NOT NULL,
    name          VARCHAR(120) NOT NULL,
    facility_type VARCHAR(32)  NOT NULL,
    location      VARCHAR(200) NOT NULL,
    contact_email VARCHAR(120) NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_facilities_code UNIQUE (code),
    INDEX idx_facilities_type (facility_type)
) ENGINE=InnoDB;

-- 2. Chemical Samples (tracked substances with storage thresholds & current location)
CREATE TABLE IF NOT EXISTS chemical_samples (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    sample_code         VARCHAR(40)   NOT NULL,
    chemical_name       VARCHAR(150)  NOT NULL,
    cas_number          VARCHAR(32)   NOT NULL,
    batch_number        VARCHAR(64)   NOT NULL,
    hazard_class        VARCHAR(32)   NOT NULL,
    quantity            DECIMAL(10,2) NOT NULL,
    unit                VARCHAR(16)   NOT NULL,
    min_temp_c          DECIMAL(5,2)  NOT NULL,
    max_temp_c          DECIMAL(5,2)  NOT NULL,
    max_humidity_pct    DECIMAL(5,2)  NOT NULL,
    current_facility_id BIGINT        NOT NULL,
    status              VARCHAR(32)   NOT NULL DEFAULT 'REGISTERED',
    created_at          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_samples_code UNIQUE (sample_code),
    CONSTRAINT chk_samples_quantity CHECK (quantity > 0),
    CONSTRAINT chk_samples_temp_range CHECK (min_temp_c <= max_temp_c),
    CONSTRAINT chk_samples_humidity_range CHECK (max_humidity_pct >= 0 AND max_humidity_pct <= 100),
    CONSTRAINT fk_samples_current_facility
        FOREIGN KEY (current_facility_id) REFERENCES facilities(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_samples_status (status),
    INDEX idx_samples_facility (current_facility_id),
    INDEX idx_samples_cas (cas_number)
) ENGINE=InnoDB;

-- 3. Custody Events (chain-of-custody audit ledger; historical records are strictly preserved)
CREATE TABLE IF NOT EXISTS custody_events (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    sample_id        BIGINT       NOT NULL,
    from_facility_id BIGINT       NULL,
    to_facility_id   BIGINT       NOT NULL,
    handler_name     VARCHAR(100) NOT NULL,
    action_type      VARCHAR(32)  NOT NULL,
    seal_number      VARCHAR(64)  NOT NULL,
    seal_intact      BOOLEAN      NOT NULL DEFAULT TRUE,
    notes            VARCHAR(500) NULL,
    event_timestamp  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_custody_sample
        FOREIGN KEY (sample_id) REFERENCES chemical_samples(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_custody_from_facility
        FOREIGN KEY (from_facility_id) REFERENCES facilities(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_custody_to_facility
        FOREIGN KEY (to_facility_id) REFERENCES facilities(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_custody_sample_time (sample_id, event_timestamp),
    INDEX idx_custody_to_facility (to_facility_id)
) ENGINE=InnoDB;

-- 4. Integrity Readings (simulated or manually entered environmental & seal checks)
CREATE TABLE IF NOT EXISTS integrity_readings (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    sample_id        BIGINT       NOT NULL,
    facility_id      BIGINT       NULL,
    sensor_id        VARCHAR(64)  NOT NULL,
    temperature_c    DECIMAL(5,2) NOT NULL,
    humidity_pct     DECIMAL(5,2) NOT NULL,
    seal_intact      BOOLEAN      NOT NULL DEFAULT TRUE,
    integrity_status VARCHAR(24)  NOT NULL,
    recorded_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_readings_humidity_range CHECK (humidity_pct >= 0 AND humidity_pct <= 100),
    CONSTRAINT fk_readings_sample
        FOREIGN KEY (sample_id) REFERENCES chemical_samples(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_readings_facility
        FOREIGN KEY (facility_id) REFERENCES facilities(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_readings_sample_time (sample_id, recorded_at),
    INDEX idx_readings_status (integrity_status)
) ENGINE=InnoDB;

-- 5. Integrity Alerts (automatically or manually triggered compliance alerts)
CREATE TABLE IF NOT EXISTS integrity_alerts (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    sample_id        BIGINT       NOT NULL,
    reading_id       BIGINT       NULL,
    custody_event_id BIGINT       NULL,
    alert_type       VARCHAR(32)  NOT NULL,
    severity         VARCHAR(24)  NOT NULL,
    message          VARCHAR(500) NOT NULL,
    resolved         BOOLEAN      NOT NULL DEFAULT FALSE,
    resolved_by      VARCHAR(100) NULL,
    resolved_at      DATETIME     NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_alerts_sample
        FOREIGN KEY (sample_id) REFERENCES chemical_samples(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_alerts_reading
        FOREIGN KEY (reading_id) REFERENCES integrity_readings(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_alerts_custody_event
        FOREIGN KEY (custody_event_id) REFERENCES custody_events(id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_alerts_sample (sample_id),
    INDEX idx_alerts_open (resolved, severity)
) ENGINE=InnoDB;
