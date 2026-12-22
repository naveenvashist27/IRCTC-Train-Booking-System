package ticket.booking.services;

import com.fasterxml.jackson.core.type.TypeReference;
import ticket.booking.entities.Train;
import ticket.booking.storage.JsonStore;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Train lookup, search and persistence. */
public class TrainService {

    private final JsonStore store;
    private final List<Train> trains;

    public TrainService(JsonStore store) {
        this.store = store;
        this.trains = store.readList(JsonStore.TRAINS_FILE, new TypeReference<List<Train>>() { });
    }

    /** Trains that stop at {@code source} and later at {@code destination}; case-insensitive. */
    public synchronized List<Train> searchTrains(String source, String destination) {
        if (isBlank(source) || isBlank(destination)) {
            return List.of();
        }
        return trains.stream()
                .filter(train -> train.servesRoute(source, destination))
                .collect(Collectors.toList());
    }

    public synchronized Optional<Train> findById(String trainId) {
        return trains.stream()
                .filter(train -> train.getTrainId().equalsIgnoreCase(trainId))
                .findFirst();
    }

    public synchronized List<Train> getTrains() {
        return List.copyOf(trains);
    }

    /** Writes the current train list (including seat state) to disk. */
    public synchronized void save() {
        store.writeList(JsonStore.TRAINS_FILE, trains);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
