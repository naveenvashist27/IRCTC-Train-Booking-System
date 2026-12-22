# IRCTC Train Booking System

[![CI](https://github.com/naveenvashist27/IRCTC-Train-Booking-System/actions/workflows/ci.yml/badge.svg)](https://github.com/naveenvashist27/IRCTC-Train-Booking-System/actions/workflows/ci.yml)

A Java 17 console application that models the core of an online train reservation system: sign up, log in, search trains between two stations, book a specific seat, list your bookings and cancel them. Data is stored in JSON files.

## Features

- Sign up and log in. Passwords are hashed with BCrypt, and only the hash is stored.
- Search trains by source and destination. Matching ignores case and respects station order, so Delhi to Bangalore does not match a Bangalore to Delhi train.
- Seat map per train. Seat indices are validated, a seat cannot be booked twice, and cancelling a ticket frees its seat.
- Persistent JSON storage in a configurable data directory, written atomically (temp file and rename).
- An input-validating menu that handles non-numeric input, out-of-range choices and closed input without crashing.
- 27 JUnit 5 tests and CI on every push.

## Design

```mermaid
classDiagram
    class App {
        +main(args)
        resolveDataDir(args) Path
    }
    class Cli {
        +run()
    }
    class UserService {
        +signUp(name, password) User
        +login(name, password) Optional~User~
        +save()
    }
    class TrainService {
        +searchTrains(source, destination) List~Train~
        +findById(trainId) Optional~Train~
        +save()
    }
    class BookingService {
        +bookSeat(user, trainId, source, destination, row, seat) Ticket
        +cancelBooking(user, ticketId) boolean
        +getBookings(user) List~Ticket~
    }
    class JsonStore {
        +readList(file, type) List
        +writeList(file, items)
    }
    class User {
        userId
        name
        hashedPassword
        ticketsBooked
    }
    class Train {
        trainId
        trainNo
        stations
        stationTimes
        seats
        +servesRoute(source, destination) boolean
        +isSeatFree(row, seat) boolean
    }
    class Ticket {
        ticketId
        userId
        trainId
        source
        destination
        row
        seat
        bookedOn
    }

    App --> Cli
    Cli --> UserService
    Cli --> TrainService
    Cli --> BookingService
    BookingService --> UserService
    BookingService --> TrainService
    UserService --> JsonStore
    TrainService --> JsonStore
    User "1" o-- "*" Ticket
    Ticket ..> Train : trainId
```

Booking flow:

```mermaid
flowchart LR
    A[Search trains] --> B[Select train]
    B --> C[Pick row and seat]
    C --> D{Valid train, route and seat?}
    D -- no --> E[Show error]
    D -- yes --> F{Seat free?}
    F -- no --> E
    F -- yes --> G[Mark seat booked and add ticket]
    G --> H[Atomic write of trains.json and users.json]
    H --> I[Show ticket]
```

### Design notes

- **Hash-only passwords.** `User` has no plaintext field. Legacy files that still contain a `password` property load without error, and the field is dropped on the next save.
- **Data directory.** The directory is chosen from the `--data-dir <path>` argument, then the `irctc.data.dir` system property, then the `IRCTC_DATA_DIR` environment variable, and finally `./data`. On first run, missing files are copied from the seed files in `src/main/resources/seed`. Source files are never written to.
- **Atomic writes.** `JsonStore` writes each file to a temp file in the same directory, then renames it over the target (`ATOMIC_MOVE`, with a plain replace as a fallback). A crash mid-write leaves the previous file intact.
- **No double booking.** `BookingService` checks and updates seats while holding a single lock, and a test fires 16 concurrent requests at one seat to confirm that only one succeeds. If saving fails, the in-memory change is rolled back.
- **Tickets reference trains.** A ticket stores the train id and its zero-based row and seat instead of a copy of the train, so cancelling it can release exactly that seat.
- **Limitations.** This is a single-process CLI. There is no file locking between two running instances, and `trains.json` and `users.json` are written one after the other rather than in a single transaction. Seat maps are per train, not per travel date.

## Project structure

```text
src/main/java/ticket/booking/
├── App.java                 entry point, data directory resolution
├── cli/Cli.java             interactive menu
├── entities/                User, Train, Ticket
├── services/                UserService, TrainService, BookingService, ValidationException
├── storage/JsonStore.java   seeding and atomic JSON persistence
└── util/PasswordUtil.java   BCrypt helpers
src/main/resources/seed/     bundled trains.json and (empty) users.json
src/test/java/...            JUnit 5 tests
```

## Run

Requirements: Java 17+ and Maven 3.9+.

```bash
# Run from source (data goes to ./data)
mvn -q compile exec:java

# Use another data directory
mvn -q compile exec:java -Dexec.args="--data-dir /tmp/irctc"

# Or build a self-contained jar
mvn -B package
java -jar target/irctc.jar --data-dir ./data
```

After the first build, `mvn -q exec:java` on its own is enough.

Example session: sign up (1), log in (2), search `bangalore` to `delhi` (4), pick a train, book a seat (5), view bookings (6) and cancel using the ticket id (7). Seeded routes: Bangalore, Jaipur, Delhi (two trains) and Mumbai, Vadodara, Kota, Delhi.

To start over, delete the data directory. It is recreated from the seed files on the next run.

## Test

```bash
mvn -B verify
```

Tests use JUnit 5 with a temporary data directory per test. They cover:

- Sign-up and login, including hash-only storage, duplicate names and input validation
- Train search: route order, case and unknown stations
- Booking and cancellation, including invalid indices, double booking, concurrent booking and freeing a seat
- Persistence round trip after a restart
- Atomic writes and seeding
- A scripted CLI session

## Tech stack

Java 17, Maven, Jackson Databind, jBCrypt, JUnit 5, GitHub Actions.
