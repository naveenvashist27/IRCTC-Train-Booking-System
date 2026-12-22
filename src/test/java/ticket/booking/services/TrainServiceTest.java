package ticket.booking.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ticket.booking.entities.Train;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainServiceTest {

    @TempDir
    Path dataDir;

    private TrainService trains;

    @BeforeEach
    void setUp() {
        trains = new ServiceTestSupport(dataDir).trains;
    }

    @Test
    void findsTrainsServingTheRoute() {
        List<Train> found = trains.searchTrains("bangalore", "delhi");

        assertEquals(2, found.size());
        assertTrue(found.stream().allMatch(t -> t.servesRoute("bangalore", "delhi")));
    }

    @Test
    void searchIsCaseInsensitiveAndTrimmed() {
        assertEquals(2, trains.searchTrains("  Bangalore ", "DELHI").size());
    }

    @Test
    void intermediateStationsMatch() {
        assertEquals(1, trains.searchTrains("vadodara", "kota").size());
    }

    @Test
    void wrongDirectionOrUnknownStationFindsNothing() {
        assertTrue(trains.searchTrains("delhi", "bangalore").isEmpty());
        assertTrue(trains.searchTrains("chennai", "delhi").isEmpty());
        assertTrue(trains.searchTrains("", "delhi").isEmpty());
        assertTrue(trains.searchTrains(null, null).isEmpty());
    }

    @Test
    void findsTrainById() {
        assertTrue(trains.findById("rajdhani1").isPresent());
        assertTrue(trains.findById("missing").isEmpty());
    }
}
