package com.chemchain.app;

import com.chemchain.api.rest.RestApplicationConfig;
import com.chemchain.dao.ChemicalSampleDao;
import com.chemchain.dao.CustodyEventDao;
import com.chemchain.dao.FacilityDao;
import com.chemchain.dao.IntegrityAlertDao;
import com.chemchain.dao.IntegrityReadingDao;
import com.chemchain.dao.jdbc.JdbcChemicalSampleDao;
import com.chemchain.dao.jdbc.JdbcCustodyEventDao;
import com.chemchain.dao.jdbc.JdbcFacilityDao;
import com.chemchain.dao.jdbc.JdbcIntegrityAlertDao;
import com.chemchain.dao.jdbc.JdbcIntegrityReadingDao;
import com.chemchain.dao.jdbc.SqlScriptRunner;
import com.chemchain.dao.jdbc.TransactionManager;
import com.chemchain.service.AlertService;
import com.chemchain.service.CustodyService;
import com.chemchain.service.FacilityService;
import com.chemchain.service.IntegrityMonitoringService;
import com.chemchain.service.SampleService;
import jakarta.ws.rs.core.UriBuilder;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.grizzly.http.server.NetworkListener;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;

import java.io.IOException;
import java.net.URI;

/**
 * Embedded server lifecycle manager wiring database connectivity, DAOs, services, and Jersey/Grizzly REST API.
 */
public class ChemChainServer implements AutoCloseable {

    private final DatabaseManager databaseManager;
    private final HttpServer httpServer;
    private final URI restBaseUri;

    private ChemChainServer(DatabaseManager databaseManager, HttpServer httpServer, URI restBaseUri) {
        this.databaseManager = databaseManager;
        this.httpServer = httpServer;
        this.restBaseUri = restBaseUri;
    }

    public static ChemChainServer start(AppConfig config) {
        return start(config, config.getRestHost(), config.getRestPort());
    }

    public static ChemChainServer start(AppConfig config, String host, int port) {
        DatabaseManager db = new DatabaseManager(config);
        try {
            new SqlScriptRunner(db.getDataSource()).initializeSchemaAndSeedIfEmpty();

            TransactionManager txManager = new TransactionManager(db.getDataSource());
            FacilityDao facilityDao = new JdbcFacilityDao(db.getDataSource());
            ChemicalSampleDao sampleDao = new JdbcChemicalSampleDao(db.getDataSource());
            CustodyEventDao custodyEventDao = new JdbcCustodyEventDao(db.getDataSource());
            IntegrityReadingDao readingDao = new JdbcIntegrityReadingDao(db.getDataSource());
            IntegrityAlertDao alertDao = new JdbcIntegrityAlertDao(db.getDataSource());

            FacilityService facilityService = new FacilityService(facilityDao);
            SampleService sampleService = new SampleService(sampleDao, facilityDao, custodyEventDao, txManager);
            CustodyService custodyService = new CustodyService(
                    custodyEventDao, sampleDao, facilityDao, alertDao, txManager);
            IntegrityMonitoringService monitoringService = new IntegrityMonitoringService(
                    readingDao, alertDao, sampleDao, facilityDao, txManager);
            AlertService alertService = new AlertService(alertDao, sampleDao);

            RestApplicationConfig restConfig = new RestApplicationConfig(
                    facilityService, sampleService, custodyService, monitoringService, alertService);

            URI requestedUri = UriBuilder.fromUri("http://" + host + "/api")
                    .port(port)
                    .build();

            HttpServer server = GrizzlyHttpServerFactory.createHttpServer(requestedUri, restConfig, false);
            server.start();

            int boundPort = resolveBoundPort(server, port);
            String clientHost = "0.0.0.0".equals(host) ? "localhost" : host;
            URI actualUri = UriBuilder.fromUri("http://" + clientHost + "/api")
                    .port(boundPort)
                    .build();

            return new ChemChainServer(db, server, actualUri);
        } catch (IOException | RuntimeException ex) {
            db.close();
            throw new IllegalStateException("Failed to start ChemChain REST server", ex);
        }
    }

    private static int resolveBoundPort(HttpServer server, int fallbackPort) {
        for (NetworkListener listener : server.getListeners()) {
            return listener.getPort();
        }
        return fallbackPort;
    }

    public URI getRestBaseUri() {
        return restBaseUri;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    @Override
    public void close() {
        try {
            httpServer.shutdownNow();
        } finally {
            databaseManager.close();
        }
    }
}
