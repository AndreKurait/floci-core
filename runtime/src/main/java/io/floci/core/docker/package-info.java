/**
 * Docker conventions every Floci emulator shares: the labels it writes on the objects it creates
 * ({@link io.floci.core.docker.FlociLabels}) and the mapping from the labels it wrote before the {@code io.floci.*}
 * namespace ({@link io.floci.core.docker.LabelAliases}); whether the emulator itself runs in a container
 * ({@link io.floci.core.docker.ContainerDetector}); and the hook a service that starts containers implements so they
 * stop with the emulator ({@link io.floci.core.docker.ContainerTeardown}).
 */
package io.floci.core.docker;
