package io.floci.core.storage;

import io.floci.core.config.CoreStorageConfig;
import io.floci.core.config.FlociCoreConfig;
import io.floci.core.identity.TestIdentity;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PersistentPathValidatorTest {

    @TempDir
    Path tempDir;

    @Test
    void memoryOnlyTouchesNoFilesystem() {
        Path root = tempDir.resolve("data");

        validator(root, new StoredServices.StoredService("sqs", "memory")).validateAtBoot();

        assertFalse(Files.exists(root));
    }

    @Test
    void aStoreOnDiskCreatesThePathAndLeavesNoProbe() throws IOException {
        Path root = tempDir.resolve("data");

        validator(root, new StoredServices.StoredService("sqs", "hybrid")).validateAtBoot();

        assertTrue(Files.isDirectory(root));
        try (Stream<Path> entries = Files.list(root)) {
            assertEquals(0, entries.count(), "the write probe must not be left behind");
        }
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void anUnwritablePathFailsNamingItTheStoresAndTheVariable() throws IOException {
        Assumptions.assumeFalse("root".equals(System.getProperty("user.name")), "root ignores write permissions");
        Path readOnly = tempDir.resolve("ro");
        Files.createDirectories(readOnly);
        assertTrue(readOnly.toFile().setWritable(false));
        try {
            Path root = readOnly.resolve("data");

            IllegalStateException failure = assertThrows(IllegalStateException.class,
                    () -> validator(root, new StoredServices.StoredService("s3", "hybrid")).validateAtBoot());

            assertTrue(failure.getMessage().contains(root.toAbsolutePath().toString()), failure.getMessage());
            assertTrue(failure.getMessage().contains("FLOCI_TEST_STORAGE_PERSISTENT_PATH"), failure.getMessage());
            assertTrue(failure.getMessage().contains("s3=hybrid"), failure.getMessage());
        } finally {
            assertTrue(readOnly.toFile().setWritable(true));
        }
    }

    @Test
    void aPathThatIsAFileFails() throws IOException {
        Path root = tempDir.resolve("data");
        Files.writeString(root, "not a directory");

        assertThrows(IllegalStateException.class,
                () -> validator(root, new StoredServices.StoredService("s3", "persistent")).validateAtBoot());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void anExistingDirectoryAStoreNamesIsCheckedToo() throws IOException {
        Assumptions.assumeFalse("root".equals(System.getProperty("user.name")), "root ignores write permissions");
        Path root = tempDir.resolve("data");
        Path objects = Files.createDirectories(root.resolve("s3"));
        assertTrue(objects.toFile().setWritable(false));
        try {
            assertDoesNotThrow(() -> validator(root, new StoredServices.StoredService("s3", "memory", List.of("s3")),
                    new StoredServices.StoredService("sqs", "wal")).validateAtBoot());
            assertThrows(IllegalStateException.class,
                    () -> validator(root, new StoredServices.StoredService("s3", "wal", List.of("s3"))).validateAtBoot());
        } finally {
            assertTrue(objects.toFile().setWritable(true));
        }
        assertDoesNotThrow(() -> validator(tempDir.resolve("other"),
                new StoredServices.StoredService("s3", "wal", List.of("s3"))).validateAtBoot());
    }

    private static PersistentPathValidator validator(Path root, StoredServices.StoredService... services) {
        FlociCoreConfig config = mock(FlociCoreConfig.class);
        CoreStorageConfig storage = mock(CoreStorageConfig.class);
        when(config.storage()).thenReturn(storage);
        when(storage.persistentPath()).thenReturn(root.toString());
        return new PersistentPathValidator(config, new TestIdentity(), () -> List.of(services));
    }
}
