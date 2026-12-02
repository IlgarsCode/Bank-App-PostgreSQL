package aze.edu.itbrains.config;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatabaseConfigTest {

    @Test
    void missingPasswordIsRejected() {
        assertThrows(IllegalStateException.class, () -> DatabaseConfig.fromMap(Map.of()));
    }

    @Test
    void defaultsAreUsedWhenUrlAndUserAreNotSet() {
        DatabaseConfig config = DatabaseConfig.fromMap(Map.of("DB_PASSWORD", "secret"));
        assertEquals(DatabaseConfig.DEFAULT_URL, config.getUrl());
        assertEquals(DatabaseConfig.DEFAULT_USER, config.getUser());
    }

    @Test
    void environmentValuesOverrideDefaults() {
        DatabaseConfig config = DatabaseConfig.fromMap(Map.of(
                "DB_URL", "jdbc:postgresql://db:5432/bank",
                "DB_USER", "bank_app",
                "DB_PASSWORD", "secret"));
        assertEquals("jdbc:postgresql://db:5432/bank", config.getUrl());
        assertEquals("bank_app", config.getUser());
    }

    @Test
    void toStringDoesNotRevealPassword() {
        DatabaseConfig config = DatabaseConfig.fromMap(Map.of("DB_PASSWORD", "secret"));
        assertFalse(config.toString().contains("secret"));
    }
}
