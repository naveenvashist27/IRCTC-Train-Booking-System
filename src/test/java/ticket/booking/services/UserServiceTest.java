package ticket.booking.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ticket.booking.entities.User;
import ticket.booking.storage.JsonStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserServiceTest {

    @TempDir
    Path dataDir;

    private ServiceTestSupport app;

    @BeforeEach
    void setUp() {
        app = new ServiceTestSupport(dataDir);
    }

    @Test
    void signUpStoresOnlyTheHash() throws IOException {
        User user = app.users.signUp("alice", "secret123");

        assertNotEquals("secret123", user.getHashedPassword());
        assertTrue(user.getHashedPassword().startsWith("$2a$"));
        String json = Files.readString(dataDir.resolve(JsonStore.USERS_FILE));
        assertFalse(json.contains("secret123"));
        assertFalse(json.contains("\"password\""));
    }

    @Test
    void loginSucceedsWithCorrectPassword() {
        app.users.signUp("alice", "secret123");

        assertTrue(app.users.login("alice", "secret123").isPresent());
        assertTrue(app.users.login("ALICE", "secret123").isPresent());
    }

    @Test
    void loginFailsWithWrongPasswordOrUnknownUser() {
        app.users.signUp("alice", "secret123");

        assertTrue(app.users.login("alice", "wrong-password").isEmpty());
        assertTrue(app.users.login("bob", "secret123").isEmpty());
        assertTrue(app.users.login(null, null).isEmpty());
    }

    @Test
    void duplicateUsernameIsRejectedCaseInsensitively() {
        app.users.signUp("alice", "secret123");

        assertThrows(ValidationException.class, () -> app.users.signUp("Alice", "another123"));
        assertEquals(1, app.users.getUsers().size());
    }

    @Test
    void invalidInputIsRejected() {
        assertThrows(ValidationException.class, () -> app.users.signUp("ab", "secret123"));
        assertThrows(ValidationException.class, () -> app.users.signUp("has space", "secret123"));
        assertThrows(ValidationException.class, () -> app.users.signUp("alice", "short"));
        assertThrows(ValidationException.class, () -> app.users.signUp(null, "secret123"));
    }

    @Test
    void usersSurviveARestart() {
        app.users.signUp("alice", "secret123");

        ServiceTestSupport restarted = new ServiceTestSupport(dataDir);
        assertTrue(restarted.users.login("alice", "secret123").isPresent());
    }

    @Test
    void legacyPlaintextFieldIsIgnoredAndDroppedOnSave() throws IOException {
        Path legacyDir = dataDir.resolve("legacy");
        Files.createDirectories(legacyDir);
        Files.writeString(legacyDir.resolve(JsonStore.USERS_FILE),
                "[{\"name\":\"old\",\"password\":\"12345\",\"hashed_password\":\"$2a$10$invalid\","
                        + "\"tickets_booked\":[],\"user_id\":\"u1\"}]");

        ServiceTestSupport legacy = new ServiceTestSupport(legacyDir);
        assertTrue(legacy.users.login("old", "12345").isEmpty());
        legacy.users.save();
        assertFalse(Files.readString(legacyDir.resolve(JsonStore.USERS_FILE)).contains("12345"));
    }
}
