package ticket.booking.storage;

import com.fasterxml.jackson.core.type.TypeReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void createsDataDirFromBundledSeedFiles() {
        Path dataDir = tempDir.resolve("nested/data");
        new JsonStore(dataDir);

        assertTrue(Files.isRegularFile(dataDir.resolve(JsonStore.USERS_FILE)));
        assertTrue(Files.isRegularFile(dataDir.resolve(JsonStore.TRAINS_FILE)));
    }

    @Test
    void seedDataContainsNoPlaintextPasswords() throws IOException {
        new JsonStore(tempDir);
        String users = Files.readString(tempDir.resolve(JsonStore.USERS_FILE));
        assertFalse(users.contains("\"password\""));
    }

    @Test
    void doesNotOverwriteExistingFiles() throws IOException {
        Files.writeString(tempDir.resolve(JsonStore.USERS_FILE), "[{\"name\":\"kept\"}]");
        JsonStore store = new JsonStore(tempDir);

        List<Map<String, Object>> users = store.readList(JsonStore.USERS_FILE, new TypeReference<>() { });
        assertEquals("kept", users.get(0).get("name"));
    }

    @Test
    void writeIsAtomicAndLeavesNoTempFiles() throws IOException {
        JsonStore store = new JsonStore(tempDir);
        store.writeList(JsonStore.USERS_FILE, List.of(Map.of("name", "a"), Map.of("name", "b")));

        List<Map<String, Object>> users = store.readList(JsonStore.USERS_FILE, new TypeReference<>() { });
        assertEquals(2, users.size());
        try (Stream<Path> files = Files.list(tempDir)) {
            assertTrue(files.noneMatch(p -> p.getFileName().toString().endsWith(".tmp")));
        }
    }
}
