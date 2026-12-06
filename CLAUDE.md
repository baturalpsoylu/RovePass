# RovePass

Event and ticket booking REST API for the university course "Advanced Java Programming".
Spring Boot 4.1.1, Java 21, Maven, Spring Data JPA, H2 in memory, Flyway.
Base package: `com.rovepass` (`domain`, `repository`; `service`, `controller`, `security` to come).

## Rules
- All code in English, zero comments (`//`, `/* */`, SQL, YAML), no AI marks.
- Follow the course materials in `docs/` (JPA slides, labs, DB setup PDFs). If a course convention conflicts with generic Spring best practice, use the course convention and tell the user.
- The approved spec PDF in `docs/` is a starting blueprint. Small deviations are fine. State each adjustment briefly and keep moving.
- Work in order: domain, repositories, services, controllers, security, tests. Verify against the spec at each step.
- The user must be able to defend every line. No extra frameworks, no clever abstractions.

## Status
Written, never compiled or booted locally yet. First action: run `./mvnw clean install` and boot the app, then fix any error.
- Step 1 done: entities `User`, `Venue`, `Event`, `Ticket`, `Booking`; enums `Role`, `EventStatus`, `BookingStatus`; `RovePassApplication`.
- Step 2 done: `UserRepository`, `VenueRepository`, `EventRepository`, `TicketRepository`, `BookingRepository`.
- Schema: `src/main/resources/db/migration/V1__create_tables.sql` (unquoted names, `ticket_price DOUBLE PRECISION`).
- Next: Step 3 services (generate one ticket per seat on event creation, book N tickets, cancel, SOLD_OUT toggle), then controllers with DTOs, security, tests.

## Domain
- `Event.status` is AVAILABLE or SOLD_OUT. It becomes SOLD_OUT when free tickets reach 0 and returns to AVAILABLE on cancellation.
- Booking quantity N creates N `Booking` rows, one `Ticket` each (keeps the 1:1).
- Cancel sets `Booking.status` to CANCELLED and `ticket` to null, which frees the seat. Active means CONFIRMED.
- Remaining capacity is the number of tickets no booking references.

## Conventions
- Lombok `@Getter @Setter @NoArgsConstructor @AllArgsConstructor`; `Integer` ids with `GenerationType.IDENTITY`; explicit `@Column(name=...)`.
- `java.util.Date` for `startTime` and `bookingDate`; `Double` for `ticketPrice`.
- Enums use `@Enumerated(EnumType.STRING)`.
- All relationships are LAZY. Load what an endpoint needs with `@Query` fetch joins and named `@Param`s.
- Jackson pairs are named: `venue-events`, `event-tickets`, `user-bookings`. Booking responses go through DTOs.
- Free-seat lookups use `not exists`, never `not in` (cancelled bookings have a null `ticket_id`).
- `EventRepository.searchUpcoming(now, city, fromDate, toDate, maxPrice, Pageable)` serves GET /events, with optional filters through `:param is null or ...`. City is an exact match.
- `cascade = ALL` only on Event to Ticket.

## Step 5 security plan (approved)
- Spring Security, HTTP Basic, stateless, CSRF off.
- Add `User.password` (BCrypt hash, not null) to the entity and to V1. Seed users carry hashes.
- `UserDetailsService` backed by `UserRepository.findByUsername`; `Role` maps to `ROLE_USER` or `ROLE_ADMIN`.
- Public: `GET /events`, `GET /events/{id}`, `GET /venues/{id}`.
- `ADMIN` only: `POST` and `DELETE` on `/events` and `/venues`.
- Booking endpoints need a login. The `{username}` path variable must match the logged-in user unless ADMIN. `DELETE /bookings/{id}` is checked the same way in the service.

## Open constraints
- Sort whitelist on GET /events: `startTime`, `ticketPrice`, `title`, and `city` mapped to `venue.city`. Any other value returns 400.
- Return clean 409 errors, not raw FK or unique exceptions, for: booking the last seat concurrently (unique `ticket_id`), deleting an event or venue that still has dependents, duplicate username.
- The `:param is null` search pattern is untested on Postgres. Verify on H2 first.
- `ddl-auto` stays `none`. Schema validation is untested with `Double` and string enums.

## Course fidelity (strict)
- Treat lecture slides and labs in `docs/` as binding style references, not optional inspiration.
- When a course convention conflicts with generic Spring best practice, follow the course convention and note the trade-off briefly.
- Do not add unapproved libraries, patterns, or abstractions (no MapStruct, custom query DSLs, extra layers, etc.) unless they appear in `docs/` or the user explicitly approves them (like Spring Security).
- Keep code plain enough for the user to explain line by line in an oral defense.
