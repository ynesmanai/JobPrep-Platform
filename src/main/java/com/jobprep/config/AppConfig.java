package com.jobprep.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads application configuration from environment variables first,
 * then falls back to local {@code config.properties}.
 */
public final class AppConfig {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream fis = new FileInputStream("config.properties")) {
            PROPS.load(fis);
        } catch (IOException ignored) {
            // Optional local config file; environment variables or defaults will be used.
        }
    }

    private AppConfig() {
    }

    public static String get(String key, String defaultValue) {
        String envVal = System.getenv(key);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        String propVal = PROPS.getProperty(key);
        if (propVal != null && !propVal.isBlank()) {
            return propVal.trim();
        }
        return defaultValue;
    }
}
