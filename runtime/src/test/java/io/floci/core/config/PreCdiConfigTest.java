package io.floci.core.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreCdiConfigTest {

    @BeforeEach
    void forgetWarnings() {
        LegacyKeys.resetWarnings();
    }

    @Test
    void aSystemPropertyWinsOverTheEnvironment() {
        PreCdiConfig config = config(Map.of("floci-x.tls.https-port", "9443"),
                Map.of("FLOCI_X_TLS_HTTPS_PORT", "7443"));

        assertEquals(Optional.of("9443"), config.get("tls.https-port"));
    }

    @Test
    void theEnvironmentIsSpelledAsSmallRyeSpellsIt() {
        PreCdiConfig config = config(Map.of(), Map.of("FLOCI_X_TLS_HTTPS_PORT", "7443"));

        assertEquals("7443", config.get("tls.https-port", "443"));
        assertEquals("FLOCI_X_STORAGE_PERSISTENT_PATH", PreCdiConfig.environmentName("floci-x.storage.persistent-path"));
    }

    @Test
    void aLegacyKeyAnswersWhenTheCanonicalKeyIsUnset() {
        PreCdiConfig config = config(Map.of(), Map.of("FLOCI_X_TLS_AWS_HTTPS_PORT", "8443"));

        assertEquals(Optional.of("8443"), config.get("tls.https-port"));
        assertTrue(LegacyKeys.warned("floci-x.tls.aws-https-port"));
    }

    @Test
    void aLegacyValueIsConverted() {
        PreCdiConfig config = config(Map.of("floci-x.docker.api-timeout-seconds", "30"), Map.of());

        assertEquals(Optional.of("PT30S"), config.get("docker.api-timeout"));
    }

    @Test
    void aLegacySystemPropertyWinsOverACanonicalEnvironmentVariable() {
        PreCdiConfig config = config(Map.of("floci-x.tls.aws-https-port", "4567"),
                Map.of("FLOCI_X_TLS_HTTPS_PORT", "443"));

        assertEquals(Optional.of("4567"), config.get("tls.https-port"));
    }

    @Test
    void aBlankValueCountsAsUnset() {
        PreCdiConfig config = config(Map.of("floci-x.tls.https-port", " "), Map.of("FLOCI_X_TLS_HTTPS_PORT", "7443"));

        assertEquals(Optional.of("7443"), config.get("tls.https-port"));
        assertEquals("443", config(Map.of(), Map.of("FLOCI_X_TLS_HTTPS_PORT", "")).get("tls.https-port", "443"));
    }

    @Test
    void anUnsetKeyFallsBackToTheDefault() {
        PreCdiConfig config = config(Map.of(), Map.of());

        assertEquals("443", config.get("tls.https-port", "443"));
        assertEquals("floci-x.tls.https-port", config.name("tls.https-port"));
    }

    private static PreCdiConfig config(Map<String, String> properties, Map<String, String> environment) {
        return new PreCdiConfig(LegacyKeysInterceptorTest.IDENTITY, properties::get, environment::get);
    }
}
