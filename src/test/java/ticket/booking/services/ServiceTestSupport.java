package ticket.booking.services;

import ticket.booking.storage.JsonStore;

import java.nio.file.Path;

/** Builds a fresh set of services on top of a data directory. */
final class ServiceTestSupport {

    final JsonStore store;
    final UserService users;
    final TrainService trains;
    final BookingService bookings;

    ServiceTestSupport(Path dataDir) {
        store = new JsonStore(dataDir);
        users = new UserService(store);
        trains = new TrainService(store);
        bookings = new BookingService(users, trains);
    }
}
