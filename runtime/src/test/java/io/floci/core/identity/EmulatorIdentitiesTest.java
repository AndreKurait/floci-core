package io.floci.core.identity;

import io.floci.core.storage.WalDialect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ServiceConfigurationError;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmulatorIdentitiesTest {

    @TempDir
    Path directory;

    /** A second emulator, for the case of two listed implementations. */
    /** Listed, but its constructor fails. */
    public static final class BrokenIdentity implements EmulatorIdentity {
        public BrokenIdentity() {
            throw new IllegalStateException("cannot start");
        }

        @Override
        public String configPrefix() {
            return "floci-broken";
        }

        @Override
        public Path defaultInitHookRoot() {
            return Path.of("/etc/floci-broken/init");
        }

        @Override
        public WalDialect walDialect() {
            return WalDialect.PUT_DELETE;
        }
    }

    public static final class OtherIdentity implements EmulatorIdentity {
        @Override
        public String configPrefix() {
            return "floci-other";
        }

        @Override
        public Path defaultInitHookRoot() {
            return Path.of("/etc/floci-other/init");
        }

        @Override
        public WalDialect walDialect() {
            return WalDialect.PUT_DELETE;
        }
    }

    @Test
    void theOneListedImplementationIsLoaded() throws IOException {
        EmulatorIdentity identity = EmulatorIdentities.load(loaderListing(TestIdentity.class.getName()));

        assertInstanceOf(TestIdentity.class, identity);
        assertEquals("floci-test", identity.configPrefix());
    }

    @Test
    void noImplementationIsAnErrorThatSaysWhatToAdd() throws IOException {
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> EmulatorIdentities.load(loaderListing()));

        assertTrue(failure.getMessage().contains(EmulatorIdentities.SERVICE_FILE), failure.getMessage());
    }

    @Test
    void twoImplementationsAreAnErrorThatNamesBoth() throws IOException {
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> EmulatorIdentities.load(loaderListing(TestIdentity.class.getName(), OtherIdentity.class.getName())));

        assertTrue(failure.getMessage().contains(TestIdentity.class.getName()), failure.getMessage());
        assertTrue(failure.getMessage().contains(OtherIdentity.class.getName()), failure.getMessage());
    }

    @Test
    void anImplementationThatCannotBeCreatedIsReportedAsSuch() throws IOException {
        ServiceConfigurationError failure = assertThrows(ServiceConfigurationError.class,
                () -> EmulatorIdentities.load(loaderListing(BrokenIdentity.class.getName())));

        assertTrue(failure.getMessage().contains(BrokenIdentity.class.getName()), failure.getMessage());
    }

    @Test
    void theEnvironmentPrefixFollowsTheConfigPrefix() {
        assertEquals("FLOCI_OTHER_", new OtherIdentity().envPrefix());
        assertEquals(List.of(), new OtherIdentity().compatInitHookRoots());
    }

    @Test
    void currentFindsTheIdentityTheTestClasspathLists() {
        EmulatorIdentities.reset();
        try {
            assertInstanceOf(TestIdentity.class, EmulatorIdentities.current());
            assertEquals(EmulatorIdentities.current(), EmulatorIdentities.current());
        } finally {
            EmulatorIdentities.reset();
        }
    }

    /** A class loader that sees only a services file listing {@code implementations} (classes come from the parent). */
    private ClassLoader loaderListing(String... implementations) throws IOException {
        Path services = directory.resolve(EmulatorIdentities.SERVICE_FILE);
        Files.createDirectories(services.getParent());
        Files.writeString(services, String.join("\n", implementations) + "\n");
        return new URLClassLoader(new URL[] {directory.toUri().toURL()}, new ClassLoader(null) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                return EmulatorIdentitiesTest.class.getClassLoader().loadClass(name);
            }
        });
    }
}
