package io.floci.core.identity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.stream.Collectors;

/**
 * Finds the application's one {@link EmulatorIdentity}, before or after CDI starts.
 */
public final class EmulatorIdentities {

    static final String SERVICE_FILE = "META-INF/services/" + EmulatorIdentity.class.getName();

    private static volatile EmulatorIdentity current;

    private EmulatorIdentities() {
    }

    /**
     * The emulator's identity, loaded on first use and kept. It is looked up through the class loader that loaded
     * floci-core, which under Quarkus also sees the application, and then through the context class loader; a
     * listing whose class does not implement this {@link EmulatorIdentity} (another copy of it, in a class loader
     * of the build) is skipped.
     *
     * @throws IllegalStateException when the application lists no implementation, or more than one
     */
    public static EmulatorIdentity current() {
        EmulatorIdentity identity = current;
        if (identity == null) {
            synchronized (EmulatorIdentities.class) {
                identity = current;
                if (identity == null) {
                    identity = loadFirstVisible();
                    current = identity;
                }
            }
        }
        return identity;
    }

    private static EmulatorIdentity loadFirstVisible() {
        ClassLoader own = EmulatorIdentities.class.getClassLoader();
        ClassLoader context = Thread.currentThread().getContextClassLoader();
        IllegalStateException failure = null;
        for (ClassLoader loader : context == null || context == own ? List.of(own) : List.of(own, context)) {
            try {
                return load(loader);
            } catch (IllegalStateException notThere) {
                if (failure == null) {
                    failure = notThere;
                }
            }
        }
        throw failure;
    }

    /**
     * The one implementation {@code loader} lists in {@value #SERVICE_FILE}.
     *
     * @throws IllegalStateException when it lists none, or more than one
     */
    public static EmulatorIdentity load(ClassLoader loader) {
        List<EmulatorIdentity> found = new ArrayList<>();
        Iterator<EmulatorIdentity> providers = ServiceLoader.load(EmulatorIdentity.class, loader).iterator();
        while (providers.hasNext()) {
            try {
                found.add(providers.next());
            } catch (ServiceConfigurationError error) {
                if (error.getCause() != null) {
                    // The provider was found but could not be created: report it, not "no identity".
                    throw error;
                }
                // Listed, but built against another copy of EmulatorIdentity: not this loader's application.
            }
        }
        if (found.size() != 1) {
            throw new IllegalStateException(found.isEmpty()
                    ? "No " + EmulatorIdentity.class.getSimpleName() + " found: an emulator built on floci-core "
                            + "implements it once and lists the class in " + SERVICE_FILE
                    : "Expected one " + EmulatorIdentity.class.getSimpleName() + " but found " + found.size() + " ("
                            + found.stream().map(identity -> identity.getClass().getName())
                                    .collect(Collectors.joining(", "))
                            + ") in " + SERVICE_FILE);
        }
        return found.getFirst();
    }

    /** Forgets the loaded identity: at shutdown, and in tests that switch between applications in one JVM. */
    static void reset() {
        current = null;
    }
}
