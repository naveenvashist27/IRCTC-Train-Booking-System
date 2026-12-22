package ticket.booking.services;

import com.fasterxml.jackson.core.type.TypeReference;
import ticket.booking.entities.User;
import ticket.booking.storage.JsonStore;
import ticket.booking.util.PasswordUtil;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/** Sign-up, login and persistence of users. */
public class UserService {

    public static final int MIN_PASSWORD_LENGTH = 6;
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_.-]{3,32}");

    private final JsonStore store;
    private final List<User> users;

    public UserService(JsonStore store) {
        this.store = store;
        this.users = store.readList(JsonStore.USERS_FILE, new TypeReference<List<User>>() { });
    }

    /**
     * Registers a new user and stores only the BCrypt hash of the password.
     *
     * @throws ValidationException if the name or password is invalid or the name is taken
     */
    public synchronized User signUp(String name, String password) {
        String username = name == null ? "" : name.trim();
        if (!USERNAME.matcher(username).matches()) {
            throw new ValidationException(
                    "Username must be 3-32 characters: letters, digits, '.', '_' or '-'.");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (findByName(username).isPresent()) {
            throw new ValidationException("Username '" + username + "' is already taken.");
        }
        User user = new User(UUID.randomUUID().toString(), username, PasswordUtil.hashPassword(password));
        users.add(user);
        save();
        return user;
    }

    /** Returns the stored user when the name exists and the password matches its hash. */
    public synchronized Optional<User> login(String name, String password) {
        if (name == null || password == null) {
            return Optional.empty();
        }
        return findByName(name.trim())
                .filter(user -> PasswordUtil.checkPassword(password, user.getHashedPassword()));
    }

    public synchronized Optional<User> findByName(String name) {
        return users.stream()
                .filter(user -> user.getName() != null && user.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    public synchronized List<User> getUsers() {
        return List.copyOf(users);
    }

    /** Writes the current user list to disk. */
    public synchronized void save() {
        store.writeList(JsonStore.USERS_FILE, users);
    }
}
