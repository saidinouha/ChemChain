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
import com.chemchain.integration.soap.ChemChainSoapEndpoint;
import com.chemchain.integration.xml.SampleManifestService;
import com.chemchain.service.AlertService;
import com.chemchain.service.CustodyService;
import com.chemchain.service.FacilityService;
import com.chemchain.service.IntegrityMonitoringService;
import com.chemchain.service.SampleService;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.xml.ws.Endpoint;
import org.glassfish.grizzly.http.server.CLStaticHttpHandler;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.grizzly.http.server.NetworkListener;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;

/**
 * Embedded server lifecycle manager wiring database connectivity, DAOs, services,
 * Jersey/Grizzly REST API, and JAX-WS/Metro SOAP endpoint.
 */
public class ChemChainServer implements AutoCloseable {

    public static final String SOAP_PATH = "/soap/ChemChainService";

    private final DatabaseManager databaseManager;
    private final HttpServer restHttpServer;
    private final URI restBaseUri;
    private final com.sun.net.httpserver.HttpServer soapHttpServer;
    private final Endpoint soapEndpoint;
    private final URI soapEndpointUri;

    private ChemChainServer(DatabaseManager databaseManager,
                            HttpServer restHttpServer,
                            URI restBaseUri,
                            com.sun.net.httpserver.HttpServer soapHttpServer,
                            Endpoint soapEndpoint,
                            URI soapEndpointUri) {
        this.databaseManager = databaseManager;
        this.restHttpServer = restHttpServer;
        this.restBaseUri = restBaseUri;
        this.soapHttpServer = soapHttpServer;
        this.soapEndpoint = soapEndpoint;
        this.soapEndpointUri = soapEndpointUri;
    }

    public static ChemChainServer start(AppConfig config) {
        return start(config, config.getRestHost(), config.getRestPort(),
                config.getSoapHost(), config.getSoapPort());
    }

    public static ChemChainServer start(AppConfig config, String restHost, int restPort) {
        return start(config, restHost, restPort, restHost, 0);
    }

    public static ChemChainServer start(AppConfig config,
                                        String restHost,
                                        int restPort,
                                        String soapHost,
                                        int soapPort) {
        DatabaseManager db = new DatabaseManager(config);
        HttpServer restServer = null;
        com.sun.net.httpserver.HttpServer soapServer = null;
        Endpoint soapEndpoint = null;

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
            SampleManifestService manifestService = new SampleManifestService(
                    sampleService, facilityService, custodyService, monitoringService, alertService);

            // 1. Start Grizzly + Jersey REST server + static web UI at /
            RestApplicationConfig restConfig = new RestApplicationConfig(
                    facilityService, sampleService, custodyService, monitoringService, alertService, manifestService);
            URI requestedRestUri = UriBuilder.fromUri("http://" + restHost + "/api")
                    .port(restPort)
                    .build();
            restServer = GrizzlyHttpServerFactory.createHttpServer(requestedRestUri, restConfig, false);
            CLStaticHttpHandler staticHandler = new CLStaticHttpHandler(
                    ChemChainServer.class.getClassLoader(), "web/");
            staticHandler.setFileCacheEnabled(false);
            restServer.getServerConfiguration().addHttpHandler(staticHandler, "/");
            restServer.start();

            int boundRestPort = resolveBoundRestPort(restServer, restPort);
            String restClientHost = "0.0.0.0".equals(restHost) ? "localhost" : restHost;
            URI actualRestUri = UriBuilder.fromUri("http://" + restClientHost + "/api")
                    .port(boundRestPort)
                    .build();

            // 2. Start JAX-WS / Metro SOAP endpoint on its dedicated HTTP server
            soapServer = com.sun.net.httpserver.HttpServer.create(new InetSocketAddress(soapHost, soapPort), 0);
            soapServer.start();
            int boundSoapPort = soapServer.getAddress().getPort();
            String soapClientHost = "0.0.0.0".equals(soapHost) ? "localhost" : soapHost;

            ChemChainSoapEndpoint endpointImpl = new ChemChainSoapEndpoint(
                    sampleService, monitoringService, manifestService);
            soapEndpoint = Endpoint.create(endpointImpl);
            soapEndpoint.publish(soapServer.createContext(SOAP_PATH));

            URI actualSoapUri = URI.create("http://" + soapClientHost + ":" + boundSoapPort + SOAP_PATH);

            return new ChemChainServer(db, restServer, actualRestUri, soapServer, soapEndpoint, actualSoapUri);
        } catch (IOException | RuntimeException ex) {
            if (soapEndpoint != null) {
                try {
                    soapEndpoint.stop();
                } catch (RuntimeException ignored) {
                }
            }
            if (soapServer != null) {
                soapServer.stop(0);
            }
            if (restServer != null) {
                restServer.shutdownNow();
            }
            db.close();
            throw new IllegalStateException("Failed to start ChemChain server", ex);
        }
    }

    private static int resolveBoundRestPort(HttpServer server, int fallbackPort) {
        for (NetworkListener listener : server.getListeners()) {
            return listener.getPort();
        }
        return fallbackPort;
    }

    public URI getRestBaseUri() {
        return restBaseUri;
    }

    public URI getSoapEndpointUri() {
        return soapEndpointUri;
    }

    public URI getSoapWsdlUri() {
        return URI.create(soapEndpointUri + "?wsdl");
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    @Override
    public void close() {
        try {
            if (soapEndpoint != null) {
                soapEndpoint.stop();
            }
        } finally {
            try {
                if (soapHttpServer != null) {
                    soapHttpServer.stop(0);
                }
            } finally {
                try {
                    restHttpServer.shutdownNow();
                } finally {
                    databaseManager.close();
                }
            }
        }
    }
}
