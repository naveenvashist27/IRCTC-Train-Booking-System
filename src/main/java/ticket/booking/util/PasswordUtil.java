package ticket.booking.util;

import org.mindrot.jbcrypt.BCrypt;

/** BCrypt helpers. Plaintext passwords are never stored, only these hashes. */
public final class PasswordUtil {

    private PasswordUtil() {
    }

    public static String hashPassword(String plainPassword) {
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt());
    }

    /** Returns false instead of throwing when the stored hash is missing or malformed. */
    public static boolean checkPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || hashedPassword == null || hashedPassword.isBlank()) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (IllegalArgumentException | StringIndexOutOfBoundsException ex) {
            return false;
        }
    }
}
