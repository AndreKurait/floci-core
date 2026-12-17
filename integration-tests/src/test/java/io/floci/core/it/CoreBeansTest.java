package io.floci.core.it;

import io.floci.core.config.FlociCoreConfig;
import io.floci.core.docker.ContainerDetector;
import io.floci.core.docker.DockerHostResolver;
import io.floci.core.lifecycle.InitLifecycleState;
import io.floci.core.lifecycle.InitializationHook;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** The beans core provides are injectable without any setup by the application. */
@QuarkusTest
class CoreBeansTest {

    @Inject
    ContainerDetector containerDetector;

    @Inject
    InitLifecycleState initLifecycleState;

    @Inject
    FlociCoreConfig config;

    @Inject
    DockerHostResolver dockerHostResolver;

    @Test
    void theSharedBeansAreThere() {
        containerDetector.isRunningInContainer();
        assertFalse(initLifecycleState.isBootCompleted());
        // No Docker client in this application: the address is worked out without one.
        assertFalse(dockerHostResolver.resolve().isBlank());
        assertEquals(List.of(new File("/etc/floci-it/init/boot.d")),
                InitializationHook.BOOT.getPrimaryPaths(InitializationHook.root(config.initHooks())));
    }
}
