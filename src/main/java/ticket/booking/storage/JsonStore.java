package ticket.booking.storage;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * File-backed JSON storage rooted at a data directory.
 *
 * <p>On first use the directory is created and any missing data file is
 * copied from the seed files bundled under {@code /seed} on the classpath.
 * Every write goes to a temporary file in the same directory which is then
 * renamed over the target, so a crash never leaves a half-written file.
 */
public class JsonStore {

    public static final String USERS_FILE = "users.json";
    public static final String TRAINS_FILE = "trains.json";
    private static final String SEED_PREFIX = "/seed/";

    private final Path dataDir;
    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    public JsonStore(Path dataDir) {
        this.dataDir = dataDir.toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.dataDir);
            seedIfMissing(USERS_FILE);
            seedIfMissing(TRAINS_FILE);
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot prepare data directory " + this.dataDir, ex);
        }
    }

    public Path getDataDir() {
        return dataDir;
    }

    public <T> List<T> readList(String fileName, TypeReference<List<T>> type) {
        Path file = dataDir.resolve(fileName);
        try {
            List<T> items = mapper.readValue(file.toFile(), type);
            if (items == null) {
                throw new IOException("File contains null instead of a JSON array");
            }
            return items;
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot read " + file, ex);
        }
    }

    public void writeList(String fileName, List<?> items) {
        Path file = dataDir.resolve(fileName);
        try {
            writeAtomically(file, mapper.writeValueAsBytes(items));
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot write " + file, ex);
        }
    }

    private void seedIfMissing(String fileName) throws IOException {
        Path target = dataDir.resolve(fileName);
        if (Files.exists(target)) {
            return;
        }
        try (InputStream seed = JsonStore.class.getResourceAsStream(SEED_PREFIX + fileName)) {
            if (seed == null) {
                throw new IOException("Bundled seed file missing: " + SEED_PREFIX + fileName);
            }
            writeAtomically(target, seed.readAllBytes());
        }
    }

    private void writeAtomically(Path target, byte[] content) throws IOException {
        Path temp = Files.createTempFile(dataDir, target.getFileName().toString(), ".tmp");
        try {
            Files.write(temp, content);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
