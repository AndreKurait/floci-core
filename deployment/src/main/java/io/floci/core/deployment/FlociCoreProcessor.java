package io.floci.core.deployment;

import io.floci.core.CoreVersion;
import io.floci.core.identity.EmulatorIdentity;
import io.floci.core.identity.EmulatorIdentityProducer;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.builditem.nativeimage.ServiceProviderBuildItem;

import java.lang.reflect.Modifier;
import java.util.List;

/** Build steps of the floci-core extension. */
class FlociCoreProcessor {

    /** The name Quarkus lists among the installed features at startup. */
    static final String FEATURE = "floci-core";

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem(FEATURE);
    }

    /**
     * The runtime jar is not a bean archive, so each bean it provides is registered here. Taking the identity makes
     * every build check it, not only native builds.
     */
    @BuildStep
    AdditionalBeanBuildItem beans(EmulatorIdentityBuildItem identity) {
        return AdditionalBeanBuildItem.builder()
                .addBeanClasses(CoreVersion.class, EmulatorIdentityProducer.class)
                .setUnremovable()
                .build();
    }

    /**
     * The application lists exactly one {@link EmulatorIdentity}; it is registered so a native image finds it with
     * {@link java.util.ServiceLoader} as the JVM does. Failing here names the problem at build time instead of at the
     * first storage or configuration call.
     */
    @BuildStep
    EmulatorIdentityBuildItem emulatorIdentity(BuildProducer<ServiceProviderBuildItem> providers) {
        ServiceProviderBuildItem found = ServiceProviderBuildItem.allProvidersFromClassPath(
                EmulatorIdentity.class.getName());
        List<String> implementations = found.providers();
        if (implementations.size() != 1) {
            throw new IllegalStateException("An application built on floci-core lists exactly one "
                    + EmulatorIdentity.class.getName() + " in META-INF/services/" + EmulatorIdentity.class.getName()
                    + "; found " + (implementations.isEmpty() ? "none" : implementations));
        }
        validateIdentityProvider(implementations.getFirst(), Thread.currentThread().getContextClassLoader());
        providers.produce(found);
        return new EmulatorIdentityBuildItem(implementations.getFirst());
    }

    /** Check the provider's shape without running application initialization or its constructor during augmentation. */
    static void validateIdentityProvider(String name, ClassLoader loader) {
        ClassLoader application = loader == null ? FlociCoreProcessor.class.getClassLoader() : loader;
        try {
            Class<?> identity = Class.forName(EmulatorIdentity.class.getName(), false, application);
            Class<?> provider = Class.forName(name, false, application);
            if (!identity.isAssignableFrom(provider) || !Modifier.isPublic(provider.getModifiers())
                    || Modifier.isAbstract(provider.getModifiers())) {
                throw new IllegalStateException("Invalid " + EmulatorIdentity.class.getSimpleName() + " provider "
                        + name + ": expected a public, concrete implementation");
            }
            provider.getConstructor();
        } catch (ClassNotFoundException | NoSuchMethodException | LinkageError invalid) {
            throw new IllegalStateException("Invalid " + EmulatorIdentity.class.getSimpleName() + " provider "
                    + name + ": expected a loadable implementation with a public no-argument constructor", invalid);
        }
    }
}
