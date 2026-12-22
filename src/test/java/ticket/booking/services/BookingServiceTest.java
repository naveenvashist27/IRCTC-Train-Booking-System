package ticket.booking.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ticket.booking.entities.Ticket;
import ticket.booking.entities.Train;
import ticket.booking.entities.User;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingServiceTest {

    private static final String TRAIN = "bullet1";

    @TempDir
    Path dataDir;

    private ServiceTestSupport app;
    private User alice;
    private User bob;

    @BeforeEach
    void setUp() {
        app = new ServiceTestSupport(dataDir);
        alice = app.users.signUp("alice", "secret123");
        bob = app.users.signUp("bob", "secret456");
    }

    private Train train() {
        return app.trains.findById(TRAIN).orElseThrow();
    }

    @Test
    void bookingMarksSeatAndCreatesTicket() {
        Ticket ticket = app.bookings.bookSeat(alice, TRAIN, "bangalore", "delhi", 1, 2);

        assertFalse(train().isSeatFree(1, 2));
        assertEquals(alice.getUserId(), ticket.getUserId());
        assertEquals(1, ticket.getRow());
        assertEquals(2, ticket.getSeat());
        assertEquals(List.of(ticket), app.bookings.getBookings(alice));
    }

    @Test
    void sameSeatCannotBeBookedTwice() {
        app.bookings.bookSeat(alice, TRAIN, "bangalore", "delhi", 0, 0);

        assertThrows(ValidationException.class,
                () -> app.bookings.bookSeat(bob, TRAIN, "bangalore", "delhi", 0, 0));
        assertTrue(app.bookings.getBookings(bob).isEmpty());
    }

    @Test
    void concurrentBookingsOfOneSeatOnlySucceedOnce() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Callable<Boolean>> attempts = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            User user = i % 2 == 0 ? alice : bob;
            attempts.add(() -> {
                try {
                    app.bookings.bookSeat(user, TRAIN, "bangalore", "delhi", 3, 5);
                    return true;
                } catch (ValidationException ex) {
                    return false;
                }
            });
        }
        int successes = 0;
        for (Future<Boolean> result : pool.invokeAll(attempts)) {
            if (result.get()) {
                successes++;
            }
        }
        pool.shutdown();

        assertEquals(1, successes);
    }

    @Test
    void invalidSeatIndicesAreRejected() {
        assertThrows(ValidationException.class, () -> app.bookings.bookSeat(alice, TRAIN, "bangalore", "delhi", -1, 0));
        assertThrows(ValidationException.class, () -> app.bookings.bookSeat(alice, TRAIN, "bangalore", "delhi", 0, -1));
        assertThrows(ValidationException.class, () -> app.bookings.bookSeat(alice, TRAIN, "bangalore", "delhi", 4, 0));
        assertThrows(ValidationException.class, () -> app.bookings.bookSeat(alice, TRAIN, "bangalore", "delhi", 0, 6));
        assertTrue(app.bookings.getBookings(alice).isEmpty());
    }

    @Test
    void unknownTrainOrWrongRouteIsRejected() {
        assertThrows(ValidationException.class, () -> app.bookings.bookSeat(alice, "nope", "bangalore", "delhi", 0, 0));
        assertThrows(ValidationException.class, () -> app.bookings.bookSeat(alice, TRAIN, "delhi", "bangalore", 0, 0));
        assertThrows(ValidationException.class, () -> app.bookings.bookSeat(null, TRAIN, "bangalore", "delhi", 0, 0));
    }

    @Test
    void cancellingFreesTheSeatForRebooking() {
        Ticket ticket = app.bookings.bookSeat(alice, TRAIN, "bangalore", "delhi", 2, 3);

        assertTrue(app.bookings.cancelBooking(alice, ticket.getTicketId()));
        assertTrue(train().isSeatFree(2, 3));
        assertTrue(app.bookings.getBookings(alice).isEmpty());

        app.bookings.bookSeat(bob, TRAIN, "bangalore", "delhi", 2, 3);
        assertFalse(train().isSeatFree(2, 3));
    }

    @Test
    void cannotCancelUnknownOrSomeoneElsesTicket() {
        Ticket ticket = app.bookings.bookSeat(alice, TRAIN, "bangalore", "delhi", 0, 1);

        assertFalse(app.bookings.cancelBooking(bob, ticket.getTicketId()));
        assertFalse(app.bookings.cancelBooking(alice, "does-not-exist"));
        assertFalse(app.bookings.cancelBooking(alice, " "));
        assertFalse(train().isSeatFree(0, 1));
    }

    @Test
    void bookingsAndSeatsPersistAcrossRestart() {
        Ticket kept = app.bookings.bookSeat(alice, TRAIN, "jaipur", "delhi", 1, 1);
        Ticket cancelled = app.bookings.bookSeat(alice, TRAIN, "bangalore", "jaipur", 1, 4);
        app.bookings.cancelBooking(alice, cancelled.getTicketId());

        ServiceTestSupport restarted = new ServiceTestSupport(dataDir);
        User reloaded = restarted.users.login("alice", "secret123").orElseThrow();
        Train train = restarted.trains.findById(TRAIN).orElseThrow();

        List<Ticket> tickets = restarted.bookings.getBookings(reloaded);
        assertEquals(1, tickets.size());
        assertEquals(kept.getTicketId(), tickets.get(0).getTicketId());
        assertEquals("jaipur", tickets.get(0).getSource());
        assertFalse(train.isSeatFree(1, 1));
        assertTrue(train.isSeatFree(1, 4));

        assertTrue(restarted.bookings.cancelBooking(reloaded, kept.getTicketId()));
        assertTrue(restarted.trains.findById(TRAIN).orElseThrow().isSeatFree(1, 1));
    }
}
