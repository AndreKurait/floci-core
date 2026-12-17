package io.floci.core.it;

import io.floci.core.config.FlociCoreConfig;
import io.floci.core.identity.EmulatorIdentity;
import io.floci.core.json.CoreJackson;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * What core resolved at startup, as plain text, so the native integration test can check that the identity lookup,
 * the legacy-key interceptor and the root config mapping all work in a native image.
 */
@Path("/core-check")
public class CoreCheckResource {

    @Inject
    EmulatorIdentity identity;

    @Inject
    FlociCoreConfig config;

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String check() {
        return "prefix=" + identity.configPrefix()
                + "\nport=" + config.port()
                + "\nnetwork=" + config.docker().network().orElse("")
                + "\njackson=" + CoreJackson.maxStringLength()
                + "\n";
    }
}
