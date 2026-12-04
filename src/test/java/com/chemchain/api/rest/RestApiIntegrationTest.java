package com.chemchain.api.rest;

import com.chemchain.app.AppConfig;
import com.chemchain.app.ChemChainServer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RestApiIntegrationTest {

    private ChemChainServer server;
    private HttpClient client;
    private ObjectMapper json;
    private String baseUrl;

    private final List<Long> createdSampleIds = new ArrayList<>();
    private final List<Long> createdFacilityIds = new ArrayList<>();

    @BeforeAll
    void startServer() {
        Assumptions.assumeTrue(isPortOpen("localhost", 3306, 500),
                "Skipping REST integration tests: MySQL is not reachable on localhost:3306");

        server = ChemChainServer.start(AppConfig.load(), "127.0.0.1", 0);
        baseUrl = server.getRestBaseUri().toString();
        client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        json = new ObjectMapper();
    }

    @AfterAll
    void stopServerAndCleanup() throws SQLException {
        if (server == null) {
            return;
        }
        try (Connection conn = server.getDatabaseManager().getConnection()) {
            for (Long sampleId : createdSampleIds) {
                deleteBySampleId(conn, "integrity_alerts", sampleId);
                deleteBySampleId(conn, "integrity_readings", sampleId);
                deleteBySampleId(conn, "custody_events", sampleId);
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM chemical_samples WHERE id = ?")) {
                    ps.setLong(1, sampleId);
                    ps.executeUpdate();
                }
            }
            for (Long facilityId : createdFacilityIds) {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM facilities WHERE id = ?")) {
                    ps.setLong(1, facilityId);
                    ps.executeUpdate();
                }
            }
        } finally {
            server.close();
        }
    }

    @Test
    void facilityRetrievalAndCrudEndpoints() throws Exception {
        HttpResponse<String> listRes = get("/facilities");
        assertEquals(200, listRes.statusCode());
        JsonNode seeded = json.readTree(listRes.body());
        assertTrue(seeded.isArray() && seeded.size() >= 4);

        String code = "FAC-RST-" + suffix();
        String createBody = """
                {
                  "code": "%s",
                  "name": "REST Integration Lab",
                  "facilityType": "TESTING_LAB",
                  "location": "Bordeaux, France",
                  "contactEmail": "rest-lab@chemchain.local"
                }
                """.formatted(code);
        HttpResponse<String> createRes = post("/facilities", createBody);
        assertEquals(201, createRes.statusCode());
        JsonNode created = json.readTree(createRes.body());
        long facilityId = created.get("id").asLong();
        createdFacilityIds.add(facilityId);
        assertEquals(code, created.get("code").asText());
        assertTrue(createRes.headers().firstValue("Location").isPresent());

        HttpResponse<String> getOne = get("/facilities/" + facilityId);
        assertEquals(200, getOne.statusCode());
        assertEquals("REST Integration Lab", json.readTree(getOne.body()).get("name").asText());

        String updateBody = """
                {
                  "code": "%s",
                  "name": "Updated REST Lab",
                  "facilityType": "STORAGE_VAULT",
                  "location": "Toulouse, France",
                  "contactEmail": "updated@chemchain.local"
                }
                """.formatted(code);
        HttpResponse<String> putRes = put("/facilities/" + facilityId, updateBody);
        assertEquals(200, putRes.statusCode());
        assertEquals("Updated REST Lab", json.readTree(putRes.body()).get("name").asText());

        HttpResponse<String> deleteRes = delete("/facilities/" + facilityId);
        assertEquals(204, deleteRes.statusCode());
        createdFacilityIds.remove(facilityId);

        HttpResponse<String> afterDelete = get("/facilities/" + facilityId);
        assertEquals(404, afterDelete.statusCode());
    }

    @Test
    void sampleCrudErrorStatusesAndValidation() throws Exception {
        // Missing sample -> 404 JSON
        HttpResponse<String> missingRes = get("/samples/999999");
        assertEquals(404, missingRes.statusCode());
        JsonNode missingErr = json.readTree(missingRes.body());
        assertEquals(404, missingErr.get("status").asInt());

        // Invalid sample request (bad CAS + minTemp > maxTemp) -> 400 JSON
        String invalidSample = """
                {
                  "sampleCode": "CHM-BAD-1",
                  "chemicalName": "Invalid Chemical",
                  "casNumber": "NOT-CAS",
                  "batchNumber": "B-1",
                  "hazardClass": "FLAMMABLE",
                  "quantity": 100.00,
                  "unit": "mL",
                  "minTempC": 30.00,
                  "maxTempC": 10.00,
                  "maxHumidityPct": 50.00,
                  "currentFacilityId": 1
                }
                """;
        HttpResponse<String> badReqRes = post("/samples", invalidSample);
        assertEquals(400, badReqRes.statusCode());
        assertEquals(400, json.readTree(badReqRes.body()).get("status").asInt());

        // Malformed JSON -> 400 JSON
        HttpResponse<String> malformedRes = post("/samples", "{ invalid json ");
        assertEquals(400, malformedRes.statusCode());
        assertEquals(400, json.readTree(malformedRes.body()).get("status").asInt());

        // Valid sample creation -> 201
        String sampleCode = "CHM-RS-" + suffix();
        String validSample = """
                {
                  "sampleCode": "%s",
                  "chemicalName": "Acetonitrile HPLC",
                  "casNumber": "75-05-8",
                  "batchNumber": "BATCH-ACN-1",
                  "hazardClass": "FLAMMABLE",
                  "quantity": 500.00,
                  "unit": "mL",
                  "minTempC": 15.00,
                  "maxTempC": 25.00,
                  "maxHumidityPct": 50.00,
                  "currentFacilityId": 1
                }
                """.formatted(sampleCode);
        HttpResponse<String> createdRes = post("/samples", validSample);
        assertEquals(201, createdRes.statusCode());
        long sampleId = json.readTree(createdRes.body()).get("id").asLong();
        createdSampleIds.add(sampleId);

        // Retrieve by ID and sample code
        assertEquals(200, get("/samples/" + sampleId).statusCode());
        HttpResponse<String> byCodeRes = get("/samples/code/" + sampleCode);
        assertEquals(200, byCodeRes.statusCode());
        assertEquals(sampleCode, json.readTree(byCodeRes.body()).get("sampleCode").asText());

        // Duplicate sample code -> 409
        HttpResponse<String> dupRes = post("/samples", validSample);
        assertEquals(409, dupRes.statusCode());
        assertEquals(409, json.readTree(dupRes.body()).get("status").asInt());

        // Update and delete unreferenced sample -> 200 and 204
        String updateJson = validSample.replace("Acetonitrile HPLC", "Acetonitrile Ultra-Pure");
        HttpResponse<String> updatedRes = put("/samples/" + sampleId, updateJson);
        assertEquals(200, updatedRes.statusCode());
        assertEquals("Acetonitrile Ultra-Pure", json.readTree(updatedRes.body()).get("chemicalName").asText());

        assertEquals(204, delete("/samples/" + sampleId).statusCode());
        createdSampleIds.remove(sampleId);
    }

    @Test
    void fullLifecycleTransferReadingAlertAndResolutionViaRest() throws Exception {
        long originId = createFacility("FAC-R1-" + suffix(), "SYNTHESIS_LAB");
        long destId = createFacility("FAC-R2-" + suffix(), "STORAGE_VAULT");

        String sampleCode = "CHM-LF-" + suffix();
        String registerPayload = """
                {
                  "sampleCode": "%s",
                  "chemicalName": "Hydrogen Peroxide 30%%",
                  "casNumber": "7722-84-1",
                  "batchNumber": "BATCH-LF-1",
                  "hazardClass": "OXIDIZER",
                  "quantity": 250.00,
                  "unit": "mL",
                  "minTempC": 2.00,
                  "maxTempC": 8.00,
                  "maxHumidityPct": 45.00,
                  "currentFacilityId": %d,
                  "handlerName": "Dr. Alice Moreau",
                  "sealNumber": "SEAL-LF-101",
                  "notes": "Registered via REST"
                }
                """.formatted(sampleCode, originId);
        HttpResponse<String> regRes = post("/samples", registerPayload);
        assertEquals(201, regRes.statusCode());
        long sampleId = json.readTree(regRes.body()).get("id").asLong();
        createdSampleIds.add(sampleId);

        // 1. Transfer sample -> 201 and appends custody event
        String transferPayload = """
                {
                  "sampleId": %d,
                  "toFacilityId": %d,
                  "handlerName": "Courier Marc",
                  "actionType": "TRANSFERRED",
                  "sealNumber": "SEAL-LF-101",
                  "sealIntact": true,
                  "notes": "Transferred to storage vault"
                }
                """.formatted(sampleId, destId);
        HttpResponse<String> transferRes = post("/custody/transfers", transferPayload);
        assertEquals(201, transferRes.statusCode());
        JsonNode transferNode = json.readTree(transferRes.body());
        assertEquals(originId, transferNode.get("fromFacilityId").asLong());
        assertEquals(destId, transferNode.get("toFacilityId").asLong());

        HttpResponse<String> historyRes = get("/custody/samples/" + sampleId);
        assertEquals(200, historyRes.statusCode());
        assertEquals(2, json.readTree(historyRes.body()).size());

        // Deleting sample with custody history must return 409 Conflict
        assertEquals(409, delete("/samples/" + sampleId).statusCode());

        // 2. Submit abnormal reading -> 201 BREACH, generates alert, sample becomes COMPROMISED
        String readingPayload = """
                {
                  "sampleId": %d,
                  "sensorId": "SIM-REST-01",
                  "temperatureC": 16.50,
                  "humidityPct": 40.00,
                  "sealIntact": true
                }
                """.formatted(sampleId);
        HttpResponse<String> readingRes = post("/readings", readingPayload);
        assertEquals(201, readingRes.statusCode());
        assertEquals("BREACH", json.readTree(readingRes.body()).get("integrityStatus").asText());

        HttpResponse<String> readingsList = get("/readings/samples/" + sampleId);
        assertEquals(200, readingsList.statusCode());
        assertEquals(1, json.readTree(readingsList.body()).size());

        HttpResponse<String> sampleAfterBreach = get("/samples/" + sampleId);
        assertEquals("COMPROMISED", json.readTree(sampleAfterBreach.body()).get("status").asText());

        // 3. Retrieve alert and resolve it -> 200, then second resolve -> 409
        HttpResponse<String> alertsRes = get("/alerts/samples/" + sampleId);
        assertEquals(200, alertsRes.statusCode());
        JsonNode alerts = json.readTree(alertsRes.body());
        assertEquals(1, alerts.size());
        long alertId = alerts.get(0).get("id").asLong();
        assertFalse(alerts.get(0).get("resolved").asBoolean());

        HttpResponse<String> resolveRes = put("/alerts/" + alertId + "/resolve", "{\"resolvedBy\":\"QA Lead\"}");
        assertEquals(200, resolveRes.statusCode());
        JsonNode resolvedNode = json.readTree(resolveRes.body());
        assertTrue(resolvedNode.get("resolved").asBoolean());
        assertEquals("QA Lead", resolvedNode.get("resolvedBy").asText());

        assertEquals(409, put("/alerts/" + alertId + "/resolve", "{\"resolvedBy\":\"QA Lead\"}").statusCode());

        // 4. Retrieve XML manifest via REST -> 200 application/xml, and 404 for missing sample
        HttpRequest xmlReq = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/samples/" + sampleId + "/manifest"))
                .header("Accept", "application/xml")
                .GET()
                .build();
        HttpResponse<String> xmlRes = client.send(xmlReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, xmlRes.statusCode());
        assertTrue(xmlRes.headers().firstValue("Content-Type").orElse("").contains("application/xml"));
        assertTrue(xmlRes.body().contains("<SampleManifest"));
        assertTrue(xmlRes.body().contains(sampleCode));

        HttpRequest missingXmlReq = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/samples/999999/manifest"))
                .GET()
                .build();
        assertEquals(404, client.send(missingXmlReq, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    @Test
    void servesStaticFrontendAssetsAtRoot() throws Exception {
        String rootUrl = baseUrl.replaceFirst("/api$", "/");
        HttpResponse<String> htmlRes = client.send(
                HttpRequest.newBuilder().uri(URI.create(rootUrl)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, htmlRes.statusCode());
        assertTrue(htmlRes.body().contains("<title>ChemChain"));

        HttpResponse<String> jsRes = client.send(
                HttpRequest.newBuilder().uri(URI.create(rootUrl + "js/app.js")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, jsRes.statusCode());

        HttpResponse<String> cssRes = client.send(
                HttpRequest.newBuilder().uri(URI.create(rootUrl + "css/styles.css")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, cssRes.statusCode());
    }

    private long createFacility(String code, String type) throws Exception {
        String body = """
                {
                  "code": "%s",
                  "name": "REST Test %s",
                  "facilityType": "%s",
                  "location": "Lyon, France",
                  "contactEmail": "qa@chemchain.local"
                }
                """.formatted(code, code, type);
        HttpResponse<String> res = post("/facilities", body);
        assertEquals(201, res.statusCode());
        long id = json.readTree(res.body()).get("id").asLong();
        createdFacilityIds.add(id);
        return id;
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .GET()
                .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String jsonBody) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> put(String path, String jsonBody) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> delete(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .DELETE()
                .build();
        return client.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private String suffix() {
        return String.valueOf(System.nanoTime() % 100000);
    }

    private void deleteBySampleId(Connection conn, String table, long sampleId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + table + " WHERE sample_id = ?")) {
            ps.setLong(1, sampleId);
            ps.executeUpdate();
        }
    }

    private boolean isPortOpen(String host, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }
}
