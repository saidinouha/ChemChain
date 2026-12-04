package com.chemchain.app;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CountDownLatch;

/**
 * Bootstrap entry point for the ChemChain platform.
 */
public class ChemChainApplication {

    private static final Logger LOGGER = LoggerFactory.getLogger(ChemChainApplication.class);

    public static void main(String[] args) throws InterruptedException {
        AppConfig config = AppConfig.load();
        ChemChainServer server = ChemChainServer.start(config);
        CountDownLatch shutdownLatch = new CountDownLatch(1);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOGGER.info("Shutting down ChemChain server...");
            server.close();
            shutdownLatch.countDown();
        }, "chemchain-shutdown"));

        String webUrl = server.getRestBaseUri().toString().replaceFirst("/api$", "/");
        LOGGER.info("ChemChain Web UI available at {}", webUrl);
        LOGGER.info("ChemChain REST API started (Java {}) at {}",
                Runtime.version(), server.getRestBaseUri());
        LOGGER.info("ChemChain SOAP WSDL available at {}", server.getSoapWsdlUri());
        shutdownLatch.await();
    }
}
