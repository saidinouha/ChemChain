package com.chemchain.integration.xml.xpath;

import com.chemchain.integration.xml.XmlSecurityHelper;
import com.chemchain.integration.xml.model.SampleManifest;
import com.chemchain.model.enums.AlertSeverity;
import com.chemchain.service.exception.ValidationException;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.namespace.NamespaceContext;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;
import javax.xml.xpath.XPathFactoryConfigurationException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Executes namespace-aware XPath queries against {@link SampleManifest} XML documents.
 */
public class ManifestXPathService {

    public static final String PREFIX = "cc";

    private final XPathFactory xPathFactory;

    public ManifestXPathService() {
        this.xPathFactory = XPathFactory.newInstance();
        try {
            this.xPathFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        } catch (XPathFactoryConfigurationException ex) {
            throw new IllegalStateException("Failed to configure secure XPathFactory", ex);
        }
    }

    public String findSampleCode(String xml) {
        return evaluateString(xml, "/cc:SampleManifest/cc:sample/cc:sampleCode/text()");
    }

    public String findChemicalName(String xml) {
        return evaluateString(xml, "/cc:SampleManifest/cc:sample/cc:chemicalName/text()");
    }

    public String findCurrentFacilityName(String xml) {
        return evaluateString(xml, "/cc:SampleManifest/cc:currentFacility/cc:name/text()");
    }

    public int countCustodyEvents(String xml) {
        return evaluateNumber(xml, "count(/cc:SampleManifest/cc:custodyHistory/cc:custodyEvent)").intValue();
    }

    public List<String> findCustodyEventDates(String xml) {
        return evaluateStringList(xml, "/cc:SampleManifest/cc:custodyHistory/cc:custodyEvent/cc:eventTimestamp/text()");
    }

    public List<String> findAllIntegrityReadingSensors(String xml) {
        return evaluateStringList(xml, "/cc:SampleManifest/cc:integrityReadings/cc:reading/cc:sensorId/text()");
    }

    public List<String> findBreachReadingSensors(String xml) {
        return evaluateStringList(xml,
                "/cc:SampleManifest/cc:integrityReadings/cc:reading[cc:integrityStatus='BREACH']/cc:sensorId/text()");
    }

    public List<String> findUnresolvedAlertMessages(String xml) {
        return evaluateStringList(xml,
                "/cc:SampleManifest/cc:integrityAlerts/cc:alert[cc:resolved='false']/cc:message/text()");
    }

    public List<String> findAlertMessagesBySeverity(String xml, AlertSeverity severity) {
        if (severity == null) {
            throw new ValidationException("AlertSeverity is required");
        }
        String expr = "/cc:SampleManifest/cc:integrityAlerts/cc:alert[cc:severity='"
                + severity.name() + "']/cc:message/text()";
        return evaluateStringList(xml, expr);
    }

    public String evaluateString(String xml, String expression) {
        Document doc = XmlSecurityHelper.parseSecureDocument(xml);
        try {
            return (String) createXPath().evaluate(expression, doc, XPathConstants.STRING);
        } catch (XPathExpressionException ex) {
            throw new ValidationException("Invalid XPath expression '" + expression + "': " + ex.getMessage(), ex);
        }
    }

    public Number evaluateNumber(String xml, String expression) {
        Document doc = XmlSecurityHelper.parseSecureDocument(xml);
        try {
            return (Number) createXPath().evaluate(expression, doc, XPathConstants.NUMBER);
        } catch (XPathExpressionException ex) {
            throw new ValidationException("Invalid XPath expression '" + expression + "': " + ex.getMessage(), ex);
        }
    }

    public List<String> evaluateStringList(String xml, String expression) {
        Document doc = XmlSecurityHelper.parseSecureDocument(xml);
        try {
            NodeList nodes = (NodeList) createXPath().evaluate(expression, doc, XPathConstants.NODESET);
            List<String> results = new ArrayList<>(nodes.getLength());
            for (int i = 0; i < nodes.getLength(); i++) {
                String value = nodes.item(i).getNodeValue();
                if (value == null) {
                    value = nodes.item(i).getTextContent();
                }
                results.add(value);
            }
            return results;
        } catch (XPathExpressionException ex) {
            throw new ValidationException("Invalid XPath expression '" + expression + "': " + ex.getMessage(), ex);
        }
    }

    private XPath createXPath() {
        XPath xPath = xPathFactory.newXPath();
        xPath.setNamespaceContext(new ManifestNamespaceContext());
        return xPath;
    }

    private static final class ManifestNamespaceContext implements NamespaceContext {

        @Override
        public String getNamespaceURI(String prefix) {
            if (PREFIX.equals(prefix)) {
                return SampleManifest.NAMESPACE;
            }
            if (XMLConstants.XML_NS_PREFIX.equals(prefix)) {
                return XMLConstants.XML_NS_URI;
            }
            return XMLConstants.NULL_NS_URI;
        }

        @Override
        public String getPrefix(String namespaceURI) {
            return SampleManifest.NAMESPACE.equals(namespaceURI) ? PREFIX : null;
        }

        @Override
        public Iterator<String> getPrefixes(String namespaceURI) {
            return SampleManifest.NAMESPACE.equals(namespaceURI)
                    ? List.of(PREFIX).iterator()
                    : List.<String>of().iterator();
        }
    }
}
