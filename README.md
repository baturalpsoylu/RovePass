# RovePass

RovePass is an event and ticket booking REST API built for the university course "Advanced Java Programming". Venues host events, each event owns a fixed set of seats (tickets), and registered users book and cancel seats. Booking and cancelling keep the event status (`AVAILABLE` / `SOLD_OUT`) in sync, and a booking can be exported as an XML receipt.

## Stack

- Java 21
- Spring Boot 4.1.1, Maven
- Spring Web (MVC), Spring Data JPA (Hibernate), Lombok
- Spring Security (HTTP Basic, stateless, BCrypt)
- Flyway migrations
- PostgreSQL 17 (Docker Compose), Flyway migrations with vendor-specific seed data
- springdoc-openapi 3.2.0 (OpenAPI 3 + Swagger UI)
- JUnit 5 and MockMvc integration tests on an in-memory H2 (`test` profile)

## Running locally

Requirements: **Java 21** (`java -version` must report 21; set `JAVA_HOME` to a JDK 21 if needed, otherwise the build fails with a `release version 21 not supported` style error) and a running Docker. Maven is not needed, the project ships the Maven wrapper (`./mvnw`, or `mvnw.cmd` on Windows).

Run the tests (in-memory H2 through the `test` profile, no Docker needed):

```bash
./mvnw test
```

Run the application on PostgreSQL:

```bash
docker compose up -d --wait
./mvnw spring-boot:run
```

- PostgreSQL listens on port **55432** (database `postgres`, user `postgres`, password `postgres`). This port was chosen so it does not collide with the course `lab4` container on 55000. To use another port, set `DB_PORT` for both commands, for example `export DB_PORT=55433`.
- The API listens on http://localhost:8080. If that port is busy, start it with `SERVER_PORT=8081 ./mvnw spring-boot:run`. Flyway creates the schema and the seed data on the first start.
- Swagger UI: http://localhost:8080/swagger-ui/index.html
- The connection can be overridden with `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`.

Reset the database (stop the app first); this deletes the compose volume, and Flyway recreates everything on the next start:

```bash
docker compose down -v
```

## Seed accounts

Created by the `V2__seed_data.sql` migration, with BCrypt-hashed passwords.

| Username | Password   | Role  |
|----------|------------|-------|
| `admin`  | `admin123` | ADMIN |
| `alice`  | `user123`  | USER  |
| `bob`    | `user123`  | USER  |

The seed also contains 3 venues and 5 upcoming events with matching tickets.

### Role rules

- Public (no login): `GET /events`, `GET /events/{id}`, `GET /venues/{id}`, OpenAPI and Swagger UI. The read-only catalog is public by design; bookings and every write need a login.
- `ADMIN` only: `POST` and `DELETE` on `/events`, and `POST`, `PUT` and `DELETE` on `/venues`.
- Any logged-in user: everything under `/bookings` and `GET /auth/me`.
- A `USER` can book and list only for their own `{username}` and can cancel or fetch the receipt only of their own bookings. `ADMIN` can act on any user's bookings.
- Every route not listed is denied.
- CORS allows the Angular dev server at `http://localhost:4200`.

## Endpoints

| Method | Path | Access | Description |
|--------|------|--------|-------------|
| GET | `/events` | public | Search upcoming events with `limit`, `page`, `sort`, `direction` and optional filters |
| GET | `/events/{id}` | public | Event detail with remaining capacity |
| POST | `/events` | ADMIN | Create an event and its tickets |
| DELETE | `/events/{id}` | ADMIN | Delete an event (409 if it has bookings) |
| GET | `/venues/{id}` | public | Read a venue |
| POST | `/venues` | ADMIN | Create a venue |
| PUT | `/venues/{id}` | ADMIN | Update a venue |
| DELETE | `/venues/{id}` | ADMIN | Delete a venue (409 if it still has events) |
| POST | `/bookings/{eventId}/{username}` | owner / ADMIN | Book one or more seats |
| GET | `/bookings/user/{username}` | owner / ADMIN | List active bookings of a user |
| DELETE | `/bookings/{id}` | owner / ADMIN | Cancel a booking and free its seat |
| GET | `/bookings/{id}/receipt` | owner / ADMIN | Booking receipt as `application/xml` |
| GET | `/auth/me` | any login | Username and role of the current user |

Highlights:

- **Full CRUD on Venue**: `POST`, `GET`, `PUT`, `DELETE` on `/venues`.
- **Limit and sort search on `/events`**: `limit` (page size, default 10), `page` (default 0), `sort` (`startTime`, `ticketPrice`, `title`, `city`; anything else returns 400) and `direction` (`asc` / `desc`). The total number of matches is returned in the `X-Total-Count` header. Optional filters: `city`, `fromDate`, `toDate` (ISO date-time), `maxPrice`.
- **XML receipt**: `GET /bookings/{id}/receipt` produces XML instead of JSON.
- **`/auth/me`**: lets a client verify its Basic credentials and read its role.

Example:

```bash
curl "http://localhost:8080/events?limit=3&sort=ticketPrice&direction=desc"
curl -u alice:user123 -X POST http://localhost:8080/bookings/1/alice -H 'Content-Type: application/json' -d '{"quantity":1}'
curl -u alice:user123 http://localhost:8080/auth/me
```

## API documentation

With the app running:

- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Swagger UI: http://localhost:8080/swagger-ui/index.html

## Domain model

```mermaid
classDiagram
    class User {
        Integer id
        String username
        String password
        String email
        Role role
    }
    class Venue {
        Integer id
        String name
        String city
        Integer capacity
    }
    class Event {
        Integer id
        String title
        Date startTime
        Double ticketPrice
        EventStatus status
    }
    class Ticket {
        Integer id
        String seatNumber
    }
    class Booking {
        Integer id
        Date bookingDate
        BookingStatus status
    }
    class Role {
        <<enumeration>>
        USER
        ADMIN
    }
    class EventStatus {
        <<enumeration>>
        AVAILABLE
        SOLD_OUT
    }
    class BookingStatus {
        <<enumeration>>
        CONFIRMED
        CANCELLED
    }
    Venue "1" --> "0..*" Event : events
    Event "1" *-- "0..*" Ticket : tickets
    User "1" --> "0..*" Booking : bookings
    Booking "0..1" --> "0..1" Ticket : ticket
    User --> Role
    Event --> EventStatus
    Booking --> BookingStatus
```

Migrations: `db/migration/common/V1__create_tables.sql` is shared; `V2__seed_data.sql` exists in `db/migration/postgresql` (used at runtime) and `db/migration/h2` (used by the tests) because date arithmetic and number series differ between the two databases. Tables (`V1__create_tables.sql`): `users`, `venue`, `event`, `ticket`, `booking`. Foreign keys: `event.venue_id`, `ticket.event_id`, `booking.user_id`, `booking.ticket_id` (unique, so a seat can be held by one booking only). `ticket` also has a unique `(event_id, seat_number)`.

## AI usage

This project was built with AI assistance from two Anthropic tools, used for different jobs.

- **Claude Code** (Anthropic's CLI coding agent, running Claude models) was the coding agent. It wrote the entities, repositories, services, controllers, security configuration, Flyway migrations, tests and this README, and it ran Maven, the application and `curl` checks against PostgreSQL.
- **Claude web chat** was used as a chat assistant, not as a coding agent. I used it to draft the initial domain model and repositories, to check the code against the November specification and the course requirements, and for a final static audit of the project.

My workflow was step by step: domain, repositories, services, controllers, security, tests. I did not manually verify every file after every edit. Instead I relied on Maven test runs (`./mvnw test`), live checks against PostgreSQL with `curl`, and reviewing the diffs before deciding what to commit and push. Design decisions (domain rules, security rules, error handling) were approved by me before moving on.
