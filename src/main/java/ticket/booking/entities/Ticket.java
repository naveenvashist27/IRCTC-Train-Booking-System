package ticket.booking.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/**
 * A booked seat. The ticket references its train by id and records the seat
 * position so that cancelling it can free exactly that seat.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class Ticket {

    private String ticketId;
    private String userId;
    private String trainId;
    private String trainNo;
    private String source;
    private String destination;
    private int row;
    private int seat;
    private String bookedOn;

    public Ticket() {
    }

    public Ticket(String ticketId, String userId, String trainId, String trainNo, String source,
                  String destination, int row, int seat, String bookedOn) {
        this.ticketId = ticketId;
        this.userId = userId;
        this.trainId = trainId;
        this.trainNo = trainNo;
        this.source = source;
        this.destination = destination;
        this.row = row;
        this.seat = seat;
        this.bookedOn = bookedOn;
    }

    /** Human readable summary; seat position is shown 1-based. */
    @JsonIgnore
    public String getTicketInfo() {
        return String.format("Ticket %s | train %s (%s) | %s -> %s | row %d seat %d | booked on %s",
                ticketId, trainId, trainNo, source, destination, row + 1, seat + 1, bookedOn);
    }

    public String getTicketId() {
        return ticketId;
    }

    public void setTicketId(String ticketId) {
        this.ticketId = ticketId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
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

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    /** Zero-based row index in the train's seat grid. */
    public int getRow() {
        return row;
    }

    public void setRow(int row) {
        this.row = row;
    }

    /** Zero-based seat index within the row. */
    public int getSeat() {
        return seat;
    }

    public void setSeat(int seat) {
        this.seat = seat;
    }

    public String getBookedOn() {
        return bookedOn;
    }

    public void setBookedOn(String bookedOn) {
        this.bookedOn = bookedOn;
    }
}
