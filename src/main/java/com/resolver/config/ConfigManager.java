package com.resolver.config;

import java.io.InputStream;
import java.util.Properties;

/**
 * Centralized configuration manager that loads and caches properties from
 * columns*_config.properties. All other classes should retrieve configuration
 * values through this manager instead of loading properties independently.
 */
public class ConfigManager {
    //TODO: pass it as an args element maybe
    private static final String CONFIG_FILE = "/columns3_config.properties";
    private static final Properties properties = new Properties();

    static {
        loadProperties();
    }

    private static void loadProperties() {
        try (InputStream is = ConfigManager.class.getResourceAsStream(CONFIG_FILE)) {
            if (is != null) {
                properties.load(is);
            } else {
                System.err.println("Warning: Configuration file " + CONFIG_FILE + " not found on classpath.");
            }
        } catch (Exception e) {
            System.err.println("Failed to load configuration from " + CONFIG_FILE + ". Error: " + e.getMessage());
        }
    }

    /**
     * Get a string property with a default value.
     *
     * @param key          the property key
     * @param defaultValue the default value if property is not found
     * @return the property value or defaultValue
     */
    public static String getString(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    /**
     * Get an integer property with a default value.
     *
     * @param key          the property key
     * @param defaultValue the default value if property is not found
     * @return the property value parsed as int, or defaultValue
     */
    public static int getInt(String key, int defaultValue) {
        String value = properties.getProperty(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            System.err.println("Failed to parse integer for key '" + key + "': " + value);
            return defaultValue;
        }
    }

    /**
     * Get a double property with a default value.
     *
     * @param key          the property key
     * @param defaultValue the default value if property is not found
     * @return the property value parsed as double, or defaultValue
     */
    public static double getDouble(String key, double defaultValue) {
        String value = properties.getProperty(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            System.err.println("Failed to parse double for key '" + key + "': " + value);
            return defaultValue;
        }
    }

    public static Properties getProperties() {
        return properties;
    }

    public static String getConfigFileName() {
        return CONFIG_FILE;
    }
}
