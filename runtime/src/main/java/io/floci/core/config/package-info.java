/**
 * Configuration shared by every emulator: canonical key names under each emulator's own prefix, and the legacy keys
 * each emulator still accepts.
 *
 * <p>{@link LegacyKeysInterceptor} answers a canonical key from a legacy one, with a deprecation warning, for code that
 * reads configuration through SmallRye Config. {@link PreCdiConfig} does the same for the few configuration sources
 * that read keys by name before CDI starts. Both take their rows from {@link LegacyKey#SHARED} and the emulator's
 * {@link io.floci.core.identity.EmulatorIdentity#legacyKeys()}.
 */
package io.floci.core.config;
