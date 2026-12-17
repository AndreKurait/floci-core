package io.floci.core.identity;

import io.floci.core.storage.WalDialect;

import java.nio.file.Path;

/** The identity core's own tests run as, listed in the test classpath's services file. */
public final class TestIdentity implements EmulatorIdentity {

    @Override
    public String configPrefix() {
        return "floci-test";
    }

    @Override
    public Path defaultInitHookRoot() {
        return Path.of("/etc/floci-test/init");
    }

    @Override
    public WalDialect walDialect() {
        return WalDialect.AWS_CBOR;
    }
}
