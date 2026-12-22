package ticket.booking;

import ticket.booking.cli.Cli;
import ticket.booking.services.BookingService;
import ticket.booking.services.TrainService;
import ticket.booking.services.UserService;
import ticket.booking.storage.JsonStore;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Entry point. The data directory is taken from, in order: the
 * {@code --data-dir <path>} argument, the {@code irctc.data.dir} system
 * property, the {@code IRCTC_DATA_DIR} environment variable, or {@code ./data}.
 */
public final class App {

    static final String DEFAULT_DATA_DIR = "data";

    private App() {
    }

    public static void main(String[] args) {
        Path dataDir;
        try {
            dataDir = resolveDataDir(args);
        } catch (IllegalArgumentException ex) {
            System.err.println(ex.getMessage());
            System.err.println("Usage: java -jar irctc.jar [--data-dir <path>]");
            System.exit(2);
            return;
        }

        JsonStore store;
        UserService userService;
        TrainService trainService;
        try {
            store = new JsonStore(dataDir);
            userService = new UserService(store);
            trainService = new TrainService(store);
        } catch (UncheckedIOException ex) {
            System.err.println("Failed to load data: " + ex.getMessage());
            System.exit(1);
            return;
        }
        System.out.println("Using data directory: " + store.getDataDir());

        BookingService bookingService = new BookingService(userService, trainService);
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        new Cli(userService, trainService, bookingService, in, System.out, System.console()).run();
    }

    static Path resolveDataDir(String[] args) {
        for (int i = 0; i < args.length; i++) {
            if ("--data-dir".equals(args[i])) {
                if (i + 1 >= args.length || args[i + 1].isBlank()) {
                    throw new IllegalArgumentException("--data-dir needs a path");
                }
                return Path.of(args[i + 1]);
            }
            throw new IllegalArgumentException("Unknown argument: " + args[i]);
        }
        String property = System.getProperty("irctc.data.dir");
        if (property != null && !property.isBlank()) {
            return Path.of(property);
        }
        String env = System.getenv("IRCTC_DATA_DIR");
        if (env != null && !env.isBlank()) {
            return Path.of(env);
        }
        return Path.of(DEFAULT_DATA_DIR);
    }
}
