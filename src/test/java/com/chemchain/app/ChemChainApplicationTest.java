package com.chemchain.app;

import jakarta.ws.rs.core.Application;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.ws.Endpoint;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ChemChainApplicationTest {

    @Test
    void verifiesJava17AndJakartaDependenciesOnClasspath() {
        assertEquals(17, Runtime.version().feature(), "Expected Java 17 runtime");
        assertNotNull(Application.class);
        assertNotNull(JAXBContext.class);
        assertNotNull(Endpoint.class);
    }
}
