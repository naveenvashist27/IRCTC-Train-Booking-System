package ticket.booking.services;

import ticket.booking.entities.Ticket;
import ticket.booking.entities.Train;
import ticket.booking.entities.User;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Books and cancels seats. All seat changes go through one lock so a seat can
 * never be handed out twice, and every change is persisted before returning.
 */
public class BookingService {

    private final UserService userService;
    private final TrainService trainService;
    private final Clock clock;
    private final Object lock = new Object();

    public BookingService(UserService userService, TrainService trainService) {
        this(userService, trainService, Clock.systemDefaultZone());
    }

    public BookingService(UserService userService, TrainService trainService, Clock clock) {
        this.userService = userService;
        this.trainService = trainService;
        this.clock = clock;
    }

    /**
     * Books the seat at zero-based (row, seat) on the given train for the user.
     *
     * @throws ValidationException if the train, route or seat is invalid or the seat is taken
     */
    public Ticket bookSeat(User user, String trainId, String source, String destination, int row, int seat) {
        if (user == null) {
            throw new ValidationException("You must be logged in to book.");
        }
        synchronized (lock) {
            Train train = trainService.findById(trainId)
                    .orElseThrow(() -> new ValidationException("Unknown train: " + trainId));
            if (!train.servesRoute(source, destination)) {
                throw new ValidationException("Train " + train.getTrainId()
                        + " does not run from " + source + " to " + destination + ".");
            }
            if (!train.hasSeat(row, seat)) {
                throw new ValidationException("Seat row " + (row + 1) + ", seat " + (seat + 1)
                        + " does not exist on train " + train.getTrainId() + ".");
            }
            if (!train.isSeatFree(row, seat)) {
                throw new ValidationException("Seat row " + (row + 1) + ", seat " + (seat + 1)
                        + " is already booked.");
            }

            Ticket ticket = new Ticket(UUID.randomUUID().toString(), user.getUserId(), train.getTrainId(),
                    train.getTrainNo(), source.trim().toLowerCase(), destination.trim().toLowerCase(),
                    row, seat, LocalDate.now(clock).toString());

            train.getSeats().get(row).set(seat, Train.BOOKED);
            user.getTicketsBooked().add(ticket);
            try {
                trainService.save();
                userService.save();
            } catch (RuntimeException ex) {
                // Undo in memory and try to restore the files so state stays consistent.
                train.getSeats().get(row).set(seat, Train.FREE);
                user.getTicketsBooked().remove(ticket);
                saveQuietly();
                throw ex;
            }
            return ticket;
        }
    }

    /** Cancels one of the user's tickets and frees its seat. Returns false if the ticket is not theirs. */
    public boolean cancelBooking(User user, String ticketId) {
        if (user == null || ticketId == null || ticketId.isBlank()) {
            return false;
        }
        synchronized (lock) {
            Optional<Ticket> found = user.getTicketsBooked().stream()
                    .filter(ticket -> ticket.getTicketId().equals(ticketId.trim()))
                    .findFirst();
            if (found.isEmpty()) {
                return false;
            }
            Ticket ticket = found.get();
            user.getTicketsBooked().remove(ticket);
            trainService.findById(ticket.getTrainId()).ifPresent(train -> {
                if (train.hasSeat(ticket.getRow(), ticket.getSeat())) {
                    train.getSeats().get(ticket.getRow()).set(ticket.getSeat(), Train.FREE);
                }
            });
            trainService.save();
            userService.save();
            return true;
        }
    }

    public List<Ticket> getBookings(User user) {
        synchronized (lock) {
            return user == null ? List.of() : List.copyOf(user.getTicketsBooked());
        }
    }

    private void saveQuietly() {
        try {
            trainService.save();
            userService.save();
        } catch (RuntimeException ignored) {
            // The original failure is rethrown by the caller.
        }
    }
}
