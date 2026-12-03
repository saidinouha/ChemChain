package com.chemchain.app;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Properties;

/**
 * Loads ChemChain configuration from classpath properties with environment variable overrides.
 */
public class AppConfig {

    private static final String DEFAULT_PROPERTIES = "application.properties";
    private static final String LOCAL_DB_PROPERTIES = "database.properties";

    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    /**
     * Loads default configuration from {@code application.properties}, optional {@code database.properties},
     * and system environment variables.
     */
    public static AppConfig load() {
        return load(System.getenv());
    }

    /**
     * Loads configuration using the supplied environment map (useful for unit testing).
     */
    public static AppConfig load(Map<String, String> env) {
        Properties props = new Properties();
        loadFromClasspath(props, DEFAULT_PROPERTIES, true);
        loadFromClasspath(props, LOCAL_DB_PROPERTIES, false);

        overrideIfPresent(props, "db.url", env.get("CHEMCHAIN_DB_URL"));
        overrideIfPresent(props, "db.username", env.get("CHEMCHAIN_DB_USER"));
        overrideIfPresent(props, "db.password", env.get("CHEMCHAIN_DB_PASSWORD"));

        return new AppConfig(props);
    }

    private static void loadFromClasspath(Properties target, String resourceName, boolean required) {
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (in == null) {
                if (required) {
                    throw new IllegalStateException("Required configuration file not found on classpath: " + resourceName);
                }
                return;
            }
            target.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load configuration resource: " + resourceName, e);
        }
    }

    private static void overrideIfPresent(Properties target, String key, String value) {
        if (value != null && !value.isBlank()) {
            target.setProperty(key, value);
        }
    }

    public String getDbUrl() {
        return properties.getProperty("db.url", "");
    }

    public String getDbUsername() {
        return properties.getProperty("db.username", "");
    }

    public String getDbPassword() {
        return properties.getProperty("db.password", "");
    }

    public int getDbPoolMaxSize() {
        return Integer.parseInt(properties.getProperty("db.pool.maxSize", "10"));
    }

    public long getDbConnectionTimeoutMs() {
        return Long.parseLong(properties.getProperty("db.pool.connectionTimeoutMs", "3000"));
    }

    public String getRestHost() {
        return properties.getProperty("server.rest.host", "0.0.0.0");
    }

    public int getRestPort() {
        return Integer.parseInt(properties.getProperty("server.rest.port", "8080"));
    }

    public String getSoapHost() {
        return properties.getProperty("server.soap.host", "0.0.0.0");
    }

    public int getSoapPort() {
        return Integer.parseInt(properties.getProperty("server.soap.port", "8081"));
    }
}
