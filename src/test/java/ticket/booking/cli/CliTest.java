package ticket.booking.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ticket.booking.services.BookingService;
import ticket.booking.services.TrainService;
import ticket.booking.services.UserService;
import ticket.booking.storage.JsonStore;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CliTest {

    @TempDir
    Path dataDir;

    private String run(String input) {
        JsonStore store = new JsonStore(dataDir);
        UserService users = new UserService(store);
        TrainService trains = new TrainService(store);
        BookingService bookings = new BookingService(users, trains);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        new Cli(users, trains, bookings, new BufferedReader(new StringReader(input)), out, null).run();
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void fullSessionSignUpLoginSearchAndBook() {
        String output = run(String.join("\n",
                "1", "carol", "password1",
                "2", "carol", "password1",
                "4", "bangalore", "delhi", "1",
                "5", "1", "1",
                "6",
                "0", ""));

        assertTrue(output.contains("Signup successful"), output);
        assertTrue(output.contains("Login successful"), output);
        assertTrue(output.contains("Trains found: 2"), output);
        assertTrue(output.contains("Booked!"), output);
        assertTrue(output.contains("Your bookings (1)"), output);
    }

    @Test
    void badInputIsReportedInsteadOfCrashing() {
        String output = run(String.join("\n",
                "abc",
                "5",
                "1", "x", "password1",
                "4", "bangalore", "delhi", "9", "zero", "1",
                "0", ""));

        assertTrue(output.contains("Please enter a number from the menu."), output);
        assertTrue(output.contains("Please log in first"), output);
        assertTrue(output.contains("Error: Username must be"), output);
        assertTrue(output.contains("Please enter a whole number between 1 and 2."), output);
    }

    @Test
    void endOfInputExitsCleanly() {
        String output = run("1\ncarol\n");
        assertTrue(output.contains("Input closed"), output);
    }
}
