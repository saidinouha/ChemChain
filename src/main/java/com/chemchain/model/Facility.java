package com.chemchain.model;

import com.chemchain.model.enums.FacilityType;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a laboratory, storage vault, or transit hub participating in chemical sample custody.
 */
public class Facility {

    private Long id;
    private String code;
    private String name;
    private FacilityType facilityType;
    private String location;
    private String contactEmail;
    private LocalDateTime createdAt;

    public Facility() {
    }

    public Facility(Long id, String code, String name, FacilityType facilityType,
                    String location, String contactEmail, LocalDateTime createdAt) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.facilityType = facilityType;
        this.location = location;
        this.contactEmail = contactEmail;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public FacilityType getFacilityType() {
        return facilityType;
    }

    public void setFacilityType(FacilityType facilityType) {
        this.facilityType = facilityType;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Facility facility)) return false;
        return Objects.equals(id, facility.id) && Objects.equals(code, facility.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, code);
    }

    @Override
    public String toString() {
        return "Facility{id=" + id + ", code='" + code + "', name='" + name
                + "', facilityType=" + facilityType + ", location='" + location + "'}";
    }
}
