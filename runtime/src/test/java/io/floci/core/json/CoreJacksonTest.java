package io.floci.core.json;

import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CoreJacksonTest {

    @Test
    void jackson2sNestingLimitApplies() {
        JsonMapper mapper = CoreJackson.jsonMapper();

        assertDoesNotThrow(() -> mapper.readTree(nested(999)));
        assertThrows(JacksonException.class, () -> mapper.readTree(nested(1001)));
    }

    @Test
    void theLargePayloadLimitIsTheConfiguredOne() {
        String body = "{\"data\":\"" + "x".repeat(2_000) + "\"}";

        assertThrows(JacksonException.class, () -> CoreJackson.largePayloadMapperBuilder(1_000).build().readTree(body));
        JsonNode read = CoreJackson.largePayloadMapperBuilder(5_000).build().readTree(body);
        assertEquals(2_000, read.get("data").asString().length());
    }

    @Test
    void theStringLimitDefaultsToOneHundredMegabytes() {
        assertEquals(CoreJackson.DEFAULT_MAX_STRING_LENGTH, CoreJackson.maxStringLength());
        assertEquals(100_000_000, CoreJackson.largePayloadMapperBuilder().build().tokenStreamFactory()
                .streamReadConstraints().getMaxStringLength());
    }

    @Test
    void propertiesKeepTheirDeclaredOrderAndIsoDatesAreStrings() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("zeta", 1);
        value.put("alpha", Instant.parse("2026-12-07T00:00:00Z"));

        assertEquals("{\"zeta\":1,\"alpha\":\"2026-12-07T00:00:00Z\"}", CoreJackson.isoDateMapper().writeValueAsString(value));
    }

    @Test
    void cborReadsWhatItWrites() {
        byte[] bytes = CoreJackson.cborMapperBuilder().build().writeValueAsBytes(Map.of("k", "v"));

        assertEquals("v", CoreJackson.cborMapperBuilder().build().readTree(bytes).get("k").asString());
    }

    private static String nested(int depth) {
        return "[".repeat(depth) + "]".repeat(depth);
    }
}
