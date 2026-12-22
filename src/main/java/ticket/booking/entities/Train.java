package ticket.booking.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A train with an ordered list of stations and a seat grid where 0 means free
 * and 1 means booked.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class Train {

    public static final int FREE = 0;
    public static final int BOOKED = 1;

    private String trainId;
    private String trainNo;
    private List<List<Integer>> seats = new ArrayList<>();
    private Map<String, String> stationTimes = new LinkedHashMap<>();
    private List<String> stations = new ArrayList<>();

    public Train() {
    }

    public Train(String trainId, String trainNo, List<List<Integer>> seats,
                 Map<String, String> stationTimes, List<String> stations) {
        this.trainId = trainId;
        this.trainNo = trainNo;
        this.seats = seats;
        this.stationTimes = stationTimes;
        this.stations = stations;
    }

    /** True when both stations are on this train's route and the source comes first. */
    public boolean servesRoute(String source, String destination) {
        int from = indexOfStation(source);
        int to = indexOfStation(destination);
        return from != -1 && to != -1 && from < to;
    }

    private int indexOfStation(String station) {
        if (station == null || stations == null) {
            return -1;
        }
        String wanted = station.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < stations.size(); i++) {
            if (stations.get(i).toLowerCase(Locale.ROOT).equals(wanted)) {
                return i;
            }
        }
        return -1;
    }

    /** True when (row, seat) is inside the seat grid. Indices are zero-based. */
    public boolean hasSeat(int row, int seat) {
        return seats != null
                && row >= 0 && row < seats.size()
                && seats.get(row) != null
                && seat >= 0 && seat < seats.get(row).size();
    }

    public boolean isSeatFree(int row, int seat) {
        return hasSeat(row, seat) && seats.get(row).get(seat) == FREE;
    }

    @JsonIgnore
    public int getFreeSeatCount() {
        if (seats == null) {
            return 0;
        }
        int free = 0;
        for (List<Integer> row : seats) {
            for (Integer value : row) {
                if (value != null && value == FREE) {
                    free++;
                }
            }
        }
        return free;
    }

    @JsonIgnore
    public String getTrainInfo() {
        return String.format("Train %s (no. %s), %d seats free", trainId, trainNo, getFreeSeatCount());
    }

    public String getTrainId() {
        return trainId;
    }

    public void setTrainId(String trainId) {
        this.trainId = trainId;
    }

    public String getTrainNo() {
        return trainNo;
    }

    public void setTrainNo(String trainNo) {
        this.trainNo = trainNo;
    }

    public List<List<Integer>> getSeats() {
        return seats;
    }

    public void setSeats(List<List<Integer>> seats) {
        this.seats = seats;
    }

    public Map<String, String> getStationTimes() {
        return stationTimes;
    }

    public void setStationTimes(Map<String, String> stationTimes) {
        this.stationTimes = stationTimes;
    }

    public List<String> getStations() {
        return stations;
    }

    public void setStations(List<String> stations) {
        this.stations = stations;
    }
}
