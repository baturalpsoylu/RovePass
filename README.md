# RovePass

RovePass is an event and ticket booking REST API built for the university course "Advanced Java Programming". Venues host events, each event owns a fixed set of seats (tickets), and registered users book and cancel seats. Booking and cancelling keep the event status (`AVAILABLE` / `SOLD_OUT`) in sync, and a booking can be exported as an XML receipt.

## Stack

- Java 21
- Spring Boot 4.1.1, Maven
- Spring Web (MVC), Spring Data JPA (Hibernate), Lombok
- Spring Security (HTTP Basic, stateless, BCrypt)
- Flyway migrations
- PostgreSQL 16 (Docker Compose), Flyway migrations with vendor-specific seed data
- springdoc-openapi 3.2.0 (OpenAPI 3 + Swagger UI)
- JUnit 5 and MockMvc integration tests on an in-memory H2 (`test` profile)

## Running locally

Requirements: JDK 21, Maven 3.9+ (the project has no Maven wrapper) and Docker.

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
```

Start PostgreSQL (host port 55000, database `postgres`, user `postgres`, password `postgres`, the same values as the course setup):

```bash
docker compose up -d
```

If the course `lab4` Postgres container is already running on port 55000, skip this step and use it as it is.

Start the application (listens on http://localhost:8080). Flyway creates the schema and the seed data on the first start:

```bash
mvn spring-boot:run
```

The connection can be overridden with `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`.

Run the tests (they use an in-memory H2 through the `test` profile and do not need Docker):

```bash
mvn test
```

Reset the database. Stop the app, remove the compose volume, and start again; Flyway recreates the schema and the seed data:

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

- Public (no login): `GET /events`, `GET /events/{id}`, `GET /venues/{id}`, OpenAPI and Swagger UI.
- `ADMIN` only: `POST` and `DELETE` on `/events`, and `POST`, `PUT` and `DELETE` on `/venues`.
- Any logged-in user: everything under `/bookings` and `GET /auth/me`.
- A `USER` can book and list only for their own `{username}` and can cancel or fetch the receipt only of their own bookings. `ADMIN` can act on any user's bookings.
- Every route not listed is denied.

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
curl -u alice:user123 -X POST http://localhost:8080/bookings/1/alice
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

This project was built with AI assistance. Claude Code (Anthropic's CLI coding agent, running Claude models) was used as the main tool to scaffold and write the entities, repositories, services, controllers, security configuration, Flyway migrations, tests and this README. I worked with it step by step in the order domain, repositories, services, controllers, security, tests, and reviewed the code at each step against the course materials and the project specification, compiling, running and testing after each stage. Design decisions (domain rules, security rules, error handling) were checked and approved by me before moving on.
