package com.chemchain.integration.xml.model;

import com.chemchain.model.enums.FacilityType;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;

/**
 * JAXB representation of the facility currently holding the sample.
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(propOrder = {
        "id",
        "code",
        "name",
        "facilityType",
        "location",
        "contactEmail"
})
public class FacilityInfo {

    private Long id;

    @XmlElement(required = true)
    private String code;

    @XmlElement(required = true)
    private String name;

    @XmlElement(required = true)
    private FacilityType facilityType;

    @XmlElement(required = true)
    private String location;

    private String contactEmail;

    public FacilityInfo() {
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
}
