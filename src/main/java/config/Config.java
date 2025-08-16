package config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Properties;

public final class Config {
    private static final Properties PROPS = new Properties();

    static {
        try {
            // 1) Intentar archivo externo: ./application.properties (junto al JAR o directorio de trabajo)
            Path external = Paths.get("application.properties");
            if (Files.exists(external)) {
                try (InputStream in = Files.newInputStream(external)) {
                    PROPS.load(in);
                }
            } else {
                // 2) Fallback: classpath /application.properties
                try (InputStream in = Config.class.getResourceAsStream("/application.properties")) {
                    if (in != null) {
                        PROPS.load(in);
                    } else {
                        // 3) Último fallback: classpath /application-example.properties (para dev)
                        try (InputStream in2 = Config.class.getResourceAsStream("/application-example.properties")) {
                            if (in2 != null) {
                                PROPS.load(in2);
                            } else {
                                throw new IllegalStateException(
                                        "No se encontró application.properties ni application-example.properties");
                            }
                        }
                    }
                }
            }

            // (Opcional) Override por variables de entorno
            overrideFromEnv("db.url", "DB_URL");
            overrideFromEnv("db.user", "DB_USER");
            overrideFromEnv("db.password", "DB_PASSWORD");

        } catch (IOException e) {
            throw new RuntimeException("Error cargando configuración", e);
        }
    }

    private static void overrideFromEnv(String propKey, String envKey) {
        String v = System.getenv(envKey);
        if (v != null && !v.isBlank()) PROPS.setProperty(propKey, v);
    }

    private Config() {}

    public static String get(String key) {
        String v = PROPS.getProperty(key);
        if (v == null) throw new IllegalArgumentException("Falta propiedad: " + key);
        return v.trim();
    }
}
