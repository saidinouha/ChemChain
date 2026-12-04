@XmlSchema(
        namespace = "http://chemchain.com/xml/manifest/v1",
        elementFormDefault = XmlNsForm.QUALIFIED
)
@XmlJavaTypeAdapter(value = LocalDateTimeAdapter.class, type = LocalDateTime.class)
package com.chemchain.integration.xml.model;

import jakarta.xml.bind.annotation.XmlNsForm;
import jakarta.xml.bind.annotation.XmlSchema;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

import java.time.LocalDateTime;
