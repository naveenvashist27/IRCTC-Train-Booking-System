package ticket.booking.cli;

import ticket.booking.entities.Ticket;
import ticket.booking.entities.Train;
import ticket.booking.entities.User;
import ticket.booking.services.BookingService;
import ticket.booking.services.TrainService;
import ticket.booking.services.UserService;
import ticket.booking.services.ValidationException;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

/** Interactive text menu. Reads whole lines so bad input never crashes the loop. */
public class Cli {

    private final UserService userService;
    private final TrainService trainService;
    private final BookingService bookingService;
    private final BufferedReader in;
    private final PrintStream out;
    private final Console console;

    private User currentUser;
    private Train selectedTrain;
    private String selectedSource;
    private String selectedDestination;

    public Cli(UserService userService, TrainService trainService, BookingService bookingService,
               BufferedReader in, PrintStream out, Console console) {
        this.userService = userService;
        this.trainService = trainService;
        this.bookingService = bookingService;
        this.in = in;
        this.out = out;
        this.console = console;
    }

    /** Runs the menu until the user exits or input ends. */
    public void run() {
        out.println("Train Booking System");
        while (true) {
            printMenu();
            String choice = readLine("Choose an option: ");
            if (choice == null) {
                out.println();
                out.println("Input closed. Goodbye.");
                return;
            }
            try {
                switch (choice.trim()) {
                    case "1" -> signUp();
                    case "2" -> login();
                    case "3" -> logout();
                    case "4" -> searchTrains();
                    case "5" -> bookSeat();
                    case "6" -> showBookings();
                    case "7" -> cancelBooking();
                    case "0" -> {
                        out.println("Goodbye.");
                        return;
                    }
                    default -> out.println("Please enter a number from the menu.");
                }
            } catch (ValidationException ex) {
                out.println("Error: " + ex.getMessage());
            } catch (UncheckedIOException ex) {
                out.println("Storage error: " + ex.getMessage());
            } catch (EndOfInputException ex) {
                out.println();
                out.println("Input closed. Goodbye.");
                return;
            }
        }
    }

    private void printMenu() {
        out.println();
        out.println(currentUser == null ? "[not logged in]" : "[logged in as " + currentUser.getName() + "]");
        out.println("1. Sign up");
        out.println("2. Login");
        out.println("3. Logout");
        out.println("4. Search trains");
        out.println("5. Book a seat");
        out.println("6. My bookings");
        out.println("7. Cancel a booking");
        out.println("0. Exit");
    }

    private void signUp() {
        String name = require(readLine("Username: "));
        String password = require(readSecret("Password (min " + UserService.MIN_PASSWORD_LENGTH + " chars): "));
        User user = userService.signUp(name, password);
        out.println("Signup successful for " + user.getName() + ". You can log in now.");
    }

    private void login() {
        String name = require(readLine("Username: "));
        String password = require(readSecret("Password: "));
        userService.login(name, password).ifPresentOrElse(user -> {
            currentUser = user;
            out.println("Login successful. Welcome, " + user.getName() + ".");
        }, () -> out.println("Invalid username or password."));
    }

    private void logout() {
        if (currentUser == null) {
            out.println("You are not logged in.");
            return;
        }
        out.println("Logged out " + currentUser.getName() + ".");
        currentUser = null;
        selectedTrain = null;
    }

    private void searchTrains() {
        String source = require(readLine("Source station: ")).trim();
        String destination = require(readLine("Destination station: ")).trim();
        if (source.isEmpty() || destination.isEmpty()) {
            out.println("Source and destination are required.");
            return;
        }
        List<Train> trains = trainService.searchTrains(source, destination);
        if (trains.isEmpty()) {
            out.println("No trains found from " + source + " to " + destination + ".");
            return;
        }
        out.println("Trains found: " + trains.size());
        for (int i = 0; i < trains.size(); i++) {
            Train train = trains.get(i);
            out.println((i + 1) + ". " + train.getTrainInfo());
            for (Map.Entry<String, String> stop : train.getStationTimes().entrySet()) {
                out.println("     " + stop.getKey() + " at " + stop.getValue());
            }
        }
        int pick = readInt("Select a train (1-" + trains.size() + "): ", 1, trains.size());
        selectedTrain = trains.get(pick - 1);
        selectedSource = source;
        selectedDestination = destination;
        out.println("Selected train " + selectedTrain.getTrainId() + ".");
    }

    private void bookSeat() {
        if (!requireLogin()) {
            return;
        }
        if (selectedTrain == null) {
            out.println("Search for and select a train first (option 4).");
            return;
        }
        printSeats(selectedTrain);
        List<List<Integer>> seats = selectedTrain.getSeats();
        int row = readInt("Row (1-" + seats.size() + "): ", 1, seats.size());
        int rowSize = seats.get(row - 1).size();
        int seat = readInt("Seat (1-" + rowSize + "): ", 1, rowSize);
        Ticket ticket = bookingService.bookSeat(currentUser, selectedTrain.getTrainId(),
                selectedSource, selectedDestination, row - 1, seat - 1);
        out.println("Booked! " + ticket.getTicketInfo());
    }

    private void printSeats(Train train) {
        out.println("Seats on " + train.getTrainId() + " (. = free, X = booked):");
        List<List<Integer>> seats = train.getSeats();
        for (int r = 0; r < seats.size(); r++) {
            StringBuilder line = new StringBuilder(String.format("  row %2d: ", r + 1));
            for (Integer value : seats.get(r)) {
                line.append(value != null && value == Train.FREE ? ". " : "X ");
            }
            out.println(line.toString().stripTrailing());
        }
    }

    private void showBookings() {
        if (!requireLogin()) {
            return;
        }
        List<Ticket> tickets = bookingService.getBookings(currentUser);
        if (tickets.isEmpty()) {
            out.println("You have no bookings.");
            return;
        }
        out.println("Your bookings (" + tickets.size() + "):");
        tickets.forEach(ticket -> out.println("  " + ticket.getTicketInfo()));
    }

    private void cancelBooking() {
        if (!requireLogin()) {
            return;
        }
        String ticketId = require(readLine("Ticket ID to cancel: ")).trim();
        if (bookingService.cancelBooking(currentUser, ticketId)) {
            out.println("Booking " + ticketId + " cancelled and seat released.");
        } else {
            out.println("No booking with ID " + ticketId + " found on your account.");
        }
    }

    private boolean requireLogin() {
        if (currentUser == null) {
            out.println("Please log in first (option 2).");
            return false;
        }
        return true;
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            String line = require(readLine(prompt)).trim();
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // fall through to the message below
            }
            out.println("Please enter a whole number between " + min + " and " + max + ".");
        }
    }

    private String readSecret(String prompt) {
        if (console != null) {
            char[] secret = console.readPassword(prompt);
            return secret == null ? null : new String(secret);
        }
        return readLine(prompt);
    }

    private String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        try {
            return in.readLine();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static String require(String line) {
        if (line == null) {
            throw new EndOfInputException();
        }
        return line;
    }

    private static final class EndOfInputException extends RuntimeException {
    }
}
