package com.chemchain.integration.xml;

import com.chemchain.service.exception.ValidationException;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;

/**
 * Provides XXE-hardened XML DOM parsing and XSD schema loading.
 */
public final class XmlSecurityHelper {

    private static final String DISALLOW_DOCTYPE = "http://apache.org/xml/features/disallow-doctype-decl";
    private static final String EXTERNAL_GENERAL_ENTITIES = "http://xml.org/sax/features/external-general-entities";
    private static final String EXTERNAL_PARAMETER_ENTITIES = "http://xml.org/sax/features/external-parameter-entities";
    private static final String LOAD_EXTERNAL_DTD = "http://apache.org/xml/features/nonvalidating/load-external-dtd";

    private XmlSecurityHelper() {
    }

    /**
     * Parses an XML string using a hardened {@link DocumentBuilder} with DOCTYPE and external entities disabled.
     */
    public static Document parseSecureDocument(String xml) {
        if (xml == null || xml.isBlank()) {
            throw new ValidationException("XML content must not be empty");
        }

        try {
            DocumentBuilderFactory factory = createSecureDocumentBuilderFactory();
            DocumentBuilder builder = factory.newDocumentBuilder();
            // Suppress default stderr error printing on invalid XML; callers receive ValidationException.
            builder.setErrorHandler(null);
            try (StringReader reader = new StringReader(xml)) {
                return builder.parse(new InputSource(reader));
            }
        } catch (SAXException ex) {
            throw new ValidationException("Invalid or disallowed XML document: " + ex.getMessage(), ex);
        } catch (ParserConfigurationException | IOException ex) {
            throw new IllegalStateException("Failed to parse XML document securely", ex);
        }
    }

    /**
     * Loads and compiles an XSD schema from the classpath with external resource access disabled.
     */
    public static Schema loadSchema(String classpathResource) {
        try (InputStream schemaStream = XmlSecurityHelper.class.getClassLoader()
                .getResourceAsStream(classpathResource)) {
            if (schemaStream == null) {
                throw new IllegalStateException("XSD schema resource not found: " + classpathResource);
            }
            SchemaFactory schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            schemaFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            return schemaFactory.newSchema(new StreamSource(schemaStream));
        } catch (SAXException | IOException ex) {
            throw new IllegalStateException("Failed to load XSD schema: " + classpathResource, ex);
        }
    }

    static DocumentBuilderFactory createSecureDocumentBuilderFactory() throws ParserConfigurationException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature(DISALLOW_DOCTYPE, true);
        factory.setFeature(EXTERNAL_GENERAL_ENTITIES, false);
        factory.setFeature(EXTERNAL_PARAMETER_ENTITIES, false);
        factory.setFeature(LOAD_EXTERNAL_DTD, false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        return factory;
    }
}
