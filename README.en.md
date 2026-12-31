<!-- English translation of README.md. Keep both files in sync. -->

<p align="center">
  <img src="docs/images/banner.en.svg" alt="saga-choreography: movie ticket booking with a choreographed saga" width="100%">
</p>

<p align="center">
  <a href="README.md"><img src="docs/images/chip-lang-es.svg" alt="Leer en español"></a>
  <a href="https://github.com/bigfito/spring-boot-saga-choreography/actions/workflows/ci.yml"><img src="https://github.com/bigfito/spring-boot-saga-choreography/actions/workflows/ci.yml/badge.svg?branch=main" alt="Status of the checks"></a>
</p>

<p align="center">
  <img src="docs/images/tech-java.svg" alt="Java 25">
  <img src="docs/images/tech-spring-boot.svg" alt="Spring Boot 4.2">
  <img src="docs/images/tech-apache-kafka.svg" alt="Apache Kafka 4.3">
  <img src="docs/images/tech-postgresql.svg" alt="PostgreSQL 18">
  <img src="docs/images/tech-thymeleaf.svg" alt="Thymeleaf 3.1">
  <img src="docs/images/tech-maven.svg" alt="Maven 3.9 or later">
  <img src="docs/images/tech-docker.svg" alt="Docker Compose">
</p>

<p align="center">
  <b>Three microservices book, charge for and assign movie seats, coordinated only through events.</b><br>
  If a step fails, the others undo their part. Nobody is in charge: that is what makes it a <i>choreographed saga</i>.
</p>

<p align="center">
  <a href="#32-first-run">🚀 Get started</a> ·
  <a href="#21-overview">🧩 Architecture</a> ·
  <a href="#421-booking-service-endpoints">🔌 API</a> ·
  <a href="#25-design-decisions">🧠 Decisions</a> ·
  <a href="#6--reliability-and-operations">🔁 Reliability</a>
</p>

---

## 📚 Contents

1. [Where to start](#1--where-to-start)
   - **1.1** [The idea in one minute](#11-the-idea-in-one-minute)
   - **1.2** [Choose your reading path](#12-choose-your-reading-path)
   - **1.3** [Glossary](#13-glossary)
2. [Architecture](#2--architecture)
   - **2.1** [Overview](#21-overview)
   - **2.2** [Modules](#22-modules)
   - **2.3** [Topics and events](#23-topics-and-events)
   - **2.4** [Saga flow](#24-saga-flow)
   - **2.5** [Design decisions](#25-design-decisions)
3. [Getting started](#3--getting-started)
   - **3.1** [Requirements](#31-requirements)
   - **3.2** [First run](#32-first-run)
   - **3.3** [Your first booking](#33-your-first-booking)
   - **3.4** [From IntelliJ IDEA](#34-from-intellij-idea)
   - **3.5** [Stopping and deleting the data](#35-stopping-and-deleting-the-data)
   - **3.6** [If something does not start](#36-if-something-does-not-start)
   - **3.7** [Upgrading a database with data](#37-upgrading-a-database-with-data)
4. [Microservices](#4--microservices)
   - **4.1** [Shared elements](#41-shared-elements)
   - **4.2** [booking-service](#42-booking-service)
   - **4.3** [seat-inventory-service](#43-seat-inventory-service)
   - **4.4** [payment-service](#44-payment-service)
   - **4.5** [showcase-service](#45-showcase-service)
5. [Configuration](#5--configuration)
   - **5.1** [Environment variables](#51-environment-variables)
   - **5.2** [Application properties](#52-application-properties)
6. [Reliability and operations](#6--reliability-and-operations)
   - **6.1** [Guarantees](#61-guarantees)
   - **6.2** [Retries](#62-retries)
   - **6.3** [Concurrency and scaling](#63-concurrency-and-scaling)
   - **6.4** [Events that do not fit in Kafka](#64-events-that-do-not-fit-in-kafka)
   - **6.5** [Messages in a -dlt topic](#65-messages-in-a--dlt-topic)
7. [Tests](#7--tests)
8. [Known limitations](#8--known-limitations)
9. [License](#9--license)

---

## 1. 🎯 Where to start

### 1.1 The idea in one minute

Buying a ticket looks like a single operation, but it is three: **recording** the booking, **holding** the seat and **charging** for it. Here each one lives in a service with its own data, so no single transaction covers them all.

The solution is a **saga**: a chain of local steps in which each service tells the next one what happened through an event.

1. 🎫 You ask for a seat and get a booking code in the ![PENDING](docs/images/chip-pending.svg) status.
2. 💺 Inventory holds the seat, or rejects the booking if the seat is taken.
3. 💳 Payments tries to charge you.
   1. If the charge is approved, the seat is sold and the booking becomes ![CONFIRMED](docs/images/chip-confirmed.svg).
   2. If it is declined, the seat is released and the booking becomes ![FAILED](docs/images/chip-failed.svg).
4. ⏰ If the charge takes longer than two minutes, the booking expires: the seat is released and any charge is refunded.

### 1.2 Choose your reading path

| If you are… | You want to… | Read in this order |
|---|---|---|
| ![JUNIOR](docs/images/chip-junior.svg) | Understand it and see it work | [1.3 Glossary](#13-glossary) → [2.1 Overview](#21-overview) → [3.2 First run](#32-first-run) → [3.3 Your first booking](#33-your-first-booking) → [4.2 booking-service](#42-booking-service) |
| ![STAFF](docs/images/chip-staff.svg) | Assess the design and its risks | [2.4 Saga flow](#24-saga-flow) → [2.5 Design decisions](#25-design-decisions) → [6 Reliability and operations](#6--reliability-and-operations) → [8 Known limitations](#8--known-limitations) |

### 1.3 Glossary

| Term | What it means here |
|---|---|
| 🎭 **Choreographed saga** | Several steps in different services with no central director: each one reacts to the events of the others |
| ↩ **Compensation** | Undoing a step that was already done, such as releasing a seat or refunding a charge |
| 💺 **Seat** | Place in a show. The web page, in Spanish, calls it *butaca* |
| 📨 **Topic** | Kafka channel where events of one type are published |
| 📤 **Outbox** | Table that stores an event before it is sent, so it is not lost if the service crashes |
| ♻ **Idempotency** | Processing the same event twice has the same result as processing it once |
| 📮 **DLT** (*dead letter topic*) | Topic with the `-dlt` suffix that receives the messages that could not be processed |

---

## 2. 🧩 Architecture

### 2.1 Overview

<p align="center">
  <img src="docs/images/architecture.en.svg" alt="The client calls booking-service over HTTP or uses the web page, showcase-service, which calls booking-service and seat-inventory-service and listens to the three topics. The three services of the saga communicate through Kafka and each one stores its data in its own PostgreSQL schema" width="100%">
</p>

Two rules explain most of the design:

1. **The three services of the saga never call each other.** They only publish and consume events. The web page does use their APIs, like any other client.
2. **No service reads another service's tables.** They share the PostgreSQL instance, but each one uses its own schema.

**Colors.** Each service has its own throughout the document, the same as on the [web page](#45-showcase-service): ![booking-service](docs/images/chip-booking.svg) ![seat-inventory-service](docs/images/chip-inventory.svg) ![payment-service](docs/images/chip-payment.svg). Each topic has the color of the service that publishes to it. Green, amber and red mean that something went well, is waiting or failed.

### 2.2 Modules

| Module | Port | Responsibility | Schema |
|---|:---:|---|---|
| ![booking-service](docs/images/chip-booking.svg) | 9191 | Booking API; stores the booking and its outcome | `booking` |
| ![seat-inventory-service](docs/images/chip-inventory.svg) | 9292 | Holds, sells and releases seats; decides the outcome of the saga | `inventory` |
| ![payment-service](docs/images/chip-payment.svg) | 9393 | Charges and refunds (simulated gateway) | `payment` |
| ![showcase-service](docs/images/chip-showcase.svg) | 9494 | Web page to book seats and watch the saga step by step. It takes no part in it | n/a |
| ![movie-booking-commons](docs/images/chip-commons.svg) | n/a | Event contracts, outbox and shared configuration | n/a |

🧰 **Also used:** Thymeleaf, Spring Kafka, Spring Data JPA, Bean Validation, Spring Security, Actuator, DevTools, Flyway and Testcontainers.

### 2.3 Topics and events

| Topic | Published by | Consumed by | Event |
|---|---|---|---|
| `movie-booking-events` | ![booking-service](docs/images/chip-booking.svg) | ![seat-inventory-service](docs/images/chip-inventory.svg) | `BookingCreatedEvent` |
| `seat-reserved-topic` | ![seat-inventory-service](docs/images/chip-inventory.svg) | ![booking-service](docs/images/chip-booking.svg) ![payment-service](docs/images/chip-payment.svg) | `SeatReservationEvent` |
| `payment-events` | ![payment-service](docs/images/chip-payment.svg) | ![seat-inventory-service](docs/images/chip-inventory.svg) | `BookingPaymentEvent` |

The key of every message is the booking code, so the events of one booking arrive in order within each topic. `showcase-service` also listens to the three topics to show the saga. Each topic has a companion with the `-dlt` suffix for the messages that could not be processed.

### 2.4 Saga flow

Overview of the three services. Green marks the successful path; red marks the ones that end without a booking.

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    actor C as 👤 Client
    box rgba(0, 160, 220, 0.12)
        participant B as 🎫 booking-service
    end
    box rgba(228, 24, 110, 0.08)
        participant S as 💺 seat-inventory-service
    end
    box rgba(255, 208, 0, 0.13)
        participant P as 💳 payment-service
    end

    C->>B: POST /booking-service/bookSeat
    B-->>C: 202 PENDING
    B->>S: BookingCreatedEvent
    alt Seats not available or booking expired
        rect rgba(239, 68, 68, 0.25)
            S->>B: REJECTED
            Note over B: FAILED
        end
    else Seats held
        S->>P: LOCKED
        alt Payment approved in time
            rect rgba(34, 197, 94, 0.28)
                P->>S: BookingPaymentEvent approved
                Note over S: Seats RESERVED
                S->>B: CONFIRMED
                Note over B: CONFIRMED
            end
        else Payment declined, or deadline passed with no answer
            rect rgba(239, 68, 68, 0.25)
                opt Payment declined
                    P->>S: BookingPaymentEvent declined
                end
                Note over S: Seats AVAILABLE
                S->>B: RELEASED
                S->>P: RELEASED
                Note over B: FAILED
                Note over P: Refunds if already charged
            end
        end
    end
```

| Booking status | Meaning |
|---|---|
| ![PENDING](docs/images/chip-pending.svg) | The saga is still in progress |
| ![CONFIRMED](docs/images/chip-confirmed.svg) | Payment approved and seats sold |
| ![FAILED](docs/images/chip-failed.svg) | No booking was made. The reason is `SEATS_UNAVAILABLE`, `PAYMENT_DECLINED` or `BOOKING_EXPIRED` |

### 2.5 Design decisions

| # | Decision | What it gives | What it costs | Alternative and why not |
|:---:|---|---|---|---|
| 1 | Choreography instead of an orchestrator | Decoupled services: none of them calls another or knows the whole flow | The flow is spread out: no service of the saga knows its complete state | A central orchestrator. It shows the flow in one place, but everyone depends on it, and this project wants to teach choreography |
| 2 | Inventory decides the outcome | A single source of truth: payment and expiry compete for the same locked row and one wins | `seat-inventory-service` is critical: without it no booking moves forward or expires | Letting booking decide when the payment arrives. It does not hold the seats, so a payment and an expiry at the same time could end differently in each service |
| 3 | Transactional outbox with polling | The data and the event are saved together or not at all, with no extra infrastructure | Up to 500 ms per hop; a successful booking has four | Publishing to Kafka after saving: if the service crashes in between, the event is lost. Or reading the database changes with Debezium: less delay, but more infrastructure |
| 4 | At-least-once delivery and idempotent consumers | No event is lost and repeating one is safe | Every consumer must keep state to detect duplicates | Kafka transactions, with exactly-once delivery. They only cover Kafka: they do not include what is saved in PostgreSQL |
| 5 | Pessimistic seat locks, always in the same order | A seat is never sold twice and bookings do not deadlock each other | Bookings that want the same seats wait for their turn | Optimistic locking, with a version number. Nobody waits, but the loser finds out at the end and its work must be repeated |
| 6 | `202` response and later lookup | The API answers without waiting for the charge | The client has to poll until the outcome is known | Answering when the saga ends. It is easier for the client, but the request could stay open for the two minutes of the deadline |
| 7 | One schema per service in a single instance | Simple local operation | The instance is a single point of failure, and the services share a user: isolation is a convention | One instance per service. The isolation is real, but three PostgreSQL have to be started and maintained locally |
| 8 | Event contracts in a shared module | All the services compile against the same classes | An incompatible change requires a coordinated deployment | Copying the classes into each service: they can drift apart. Or a schema registry with Avro or Protobuf: it controls the changes, but it is one more service to maintain |
| 9 | Pragmatic hexagonal architecture, checked with ArchUnit | Domain and use cases isolated from Kafka, HTTP and shared contracts, without duplicating the JPA entities | More classes (ports, commands and dedicated enums) and explicit mapping in the adapters | Strict hexagonal, with domain entities separate from the JPA ones: it isolates more, but duplicates classes. Or traditional layers: fewer classes, but the business logic mixes with Kafka and HTTP |
| 10 | The web page is a separate service that takes no part in the saga | The whole saga can be watched without adding steps or events to it, and the credentials never reach the browser | It keeps the sagas in memory: they are forgotten on restart | Letting the browser call the APIs. It would expose the credentials and could not receive the Kafka events |

The ten decisions are still in force on 31 December 2026. The last column compares them with other common options: it is not a record of what was discussed when they were made. The date of each change is in the Git history.

Each service of the saga organizes its code into three layers whose dependencies always point inward (`adapter` → `application` → `domain`):

1. **`domain`**: JPA entities, states and business rules, unaware of events or infrastructure.
2. **`application`**: use cases, commands and outbound ports (`application.port`).
3. **`adapter`**: inbound (`in`: HTTP, Kafka listeners and scheduled jobs) and outbound (`out`: Spring Data repositories, outbox publishers and payment gateway) adapters, which never call each other.

`showcase-service` follows the same layout without a database: its domain has no JPA entities and its outbound adapters are HTTP clients, an in-memory store and the simulator. Spring configuration lives in a `config` package where it is needed.

---

## 3. 🚀 Getting started

### 3.1 Requirements

1. ☕ JDK 25
2. 📦 Maven 3.9 or later
3. 🐳 Docker up and running

> [!TIP]
> The examples use Bash syntax. On Windows, Swagger UI is an easier way to try the API, because PowerShell handles the quotes in `curl` differently. In Git Bash, run `export MSYS_NO_PATHCONV=1` before the commands that use container paths, such as `/opt/kafka` or `/tmp`.

### 3.2 First run

1. 🔑 **Set up your credentials.**
   1. Copy the template:

      ```bash
      cp .env.example .env
      ```

   2. Open `.env` and change both passwords. Use only letters, digits, `-` and `_`: Docker and Spring read symbols such as `$`, `#`, `\` or quotes in different ways. Git ignores this file.

2. 🐳 **Start PostgreSQL and Kafka.** The stack is called `saga-choreography-v1`. The command ends when PostgreSQL is ready: about half a minute the first time.

   ```bash
   docker compose up -d --wait
   ```

   On Linux without Docker Desktop, give Kafka permission on its folder first. Otherwise it stops with `AccessDeniedException`:

   ```bash
   mkdir -p data/kafka && sudo chown 1000:1000 data/kafka
   ```

3. 🔨 **Build all the modules.** If the services are running, stop them first: on Windows, a JAR in use cannot be replaced.

   ```bash
   mvn clean package -DskipTests
   ```

4. ▶ **Start the services**, each one in its own terminal and from the root of the repository. The order does not matter.
   1. Inventory:

      ```bash
      java -jar services/seat-inventory/target/seat-inventory-service-0.0.1-SNAPSHOT.jar
      ```

   2. Payments:

      ```bash
      java -jar services/payment/target/payment-service-0.0.1-SNAPSHOT.jar
      ```

   3. Bookings:

      ```bash
      java -jar services/booking/target/booking-service-0.0.1-SNAPSHOT.jar
      ```

   4. Web page (optional):

      ```bash
      java -jar services/showcase/target/showcase-service-0.0.1-SNAPSHOT.jar
      ```

Flyway creates the schemas and tables on the first start, and loads demo seats. The ones that are sold become free again after two minutes ([4.3.4](#434-seat-inventory-service-sequence-and-states)).

### 3.3 Your first booking

> [!TIP]
> If you started the web page, open <http://localhost:9494>, choose a movie and watch the saga from the browser. The page is in Spanish. The steps below do the same through the API.

1. Open Swagger UI: <http://localhost:9191/swagger-ui.html>.
2. Click **Authorize** and enter the API username and password you set in `.env`.
3. In `POST /booking-service/bookSeat`, click **Try it out** and send this body:

   ```json
   {"showId": "SHOW_202", "seatIds": ["B1"], "userId": "user-1", "amount": 1000}
   ```

4. Copy the `reservationId` from the response. The status will be ![PENDING](docs/images/chip-pending.svg).
5. Look it up in `GET /booking-service/bookings/{reservationId}`. Within a few seconds it will become ![CONFIRMED](docs/images/chip-confirmed.svg).
6. Repeat the same booking within two minutes: this time it will end as ![FAILED](docs/images/chip-failed.svg) with `SEATS_UNAVAILABLE`, because the seat is already sold.

There are more scenarios to try in [4.2.1](#421-booking-service-endpoints).

### 3.4 From IntelliJ IDEA

1. Open the root folder (the one with the parent `pom.xml`) and choose JDK 25 as the project SDK.
2. If the five modules of [2.2](#22-modules) do not show up, click *Reload All Maven Projects* in the Maven window.
3. Run these classes. The working directory must be the project root, which is the default, so they can find `.env`.
   1. `BookingServiceApplication`
   2. `SeatInventoryServiceApplication`
   3. `PaymentServiceApplication`
   4. `ShowcaseServiceApplication`, if you want the web page

> [!TIP]
> **Automatic restart:** with the services running from the IDE, *Build > Build Project* (Ctrl+F9) restarts the ones that changed within seconds, thanks to Spring Boot DevTools. DevTools is not included in the JARs and does nothing under `java -jar`.

### 3.5 Stopping and deleting the data

1. **Stop.** Stop each service with Ctrl+C in its terminal, and then the stack. The data is kept in `data/postgres` and `data/kafka`.

   ```bash
   docker compose down
   ```

2. **Start from scratch.** With the stack stopped, empty those two folders. Docker's `-v` option does not delete them.

> [!WARNING]
> If you change `DB_PASSWORD` after the first start, you will have to start from scratch: PostgreSQL only applies the password when it creates the database.

### 3.6 If something does not start

| Symptom | Likely cause | Fix |
|---|---|---|
| Docker asks you to copy `.env.example` | `.env` or `DB_PASSWORD` is missing | Step 1 of [3.2](#32-first-run) |
| A service cannot connect to PostgreSQL because of the password | It cannot find `.env`, or the password changed after the database was created | Start it from the root of the repository, or start from scratch as in [3.5](#35-stopping-and-deleting-the-data) |
| `booking-service` fails because of `app.security.password`, or `showcase-service` because of `app.booking-api.password` | `BOOKING_API_PASSWORD` is missing | Add it to `.env` |
| The web page says "Reservas no contesta" (bookings is not answering) | `booking-service` is stopped or uses other credentials | Start it with the same `.env` |
| The web page says "Inventario no contesta" (inventory is not answering) | `seat-inventory-service` is stopped, or the demo shows were not loaded | Start it, and keep `db/demo` in `FLYWAY_LOCATIONS` |
| A port is already in use | Another program uses 5433, 9092, 9191, 9292, 9393 or 9494 | Close it. The PostgreSQL port changes with `DB_PORT`; the Kafka one is fixed in `compose.yaml` |
| The API answers `401` | Missing or wrong credentials | Use the ones in `.env` |
| The booking stays `PENDING` for more than two minutes | Inventory is not running: it is the one that applies the deadline | Start it: it will reject the bookings that already expired |
| The booking ends as `BOOKING_EXPIRED` | Payments is not running, or inventory started after the deadline | Start both and repeat the booking |

Each service writes its log to the terminal where it runs. For PostgreSQL and Kafka, use `docker compose logs`.

### 3.7 Upgrading a database with data

On startup, each service applies the migrations that are missing. There are no migrations back and earlier versions do not work with the new schema, so keep a copy if you care about the data.

1. Stop the services, but not the stack, and save the copy:

   ```bash
   docker compose exec postgres pg_dump -U moviebooking -d moviebooking -Fc -f /tmp/moviebooking.dump
   docker compose cp postgres:/tmp/moviebooking.dump data/moviebooking.dump
   ```

2. Check that `data/moviebooking.dump` exists and is not empty. Without that copy you cannot go back.

3. Build and start the new version of every service. Do not mix versions.

To go back, stop the services, restore the copy and start the previous version. Run the commands one by one and do not continue if the first one fails, because the second one deletes the data:

```bash
docker compose cp data/moviebooking.dump postgres:/tmp/moviebooking.dump
docker compose exec postgres psql -U moviebooking -d moviebooking -c "DROP SCHEMA IF EXISTS booking, inventory, payment CASCADE"
docker compose exec postgres pg_restore -U moviebooking -d moviebooking /tmp/moviebooking.dump
```

> [!WARNING]
> Restoring deletes the bookings made after the copy.

---

## 4. 📦 Microservices

The three services of the saga are described in the same way: endpoints, events, validation, sequence and states, and data model. `showcase-service` only displays it.

### 4.1 Shared elements

#### 4.1.1 Data model

Everything is in the `moviebooking` database, with one schema per service that Flyway creates on startup. There are no foreign keys between schemas: what links a booking across the three services is its code, `booking_id`, a UUID created by booking-service. Each schema also has `flyway_schema_history`, the migration history.

To explore the tables:

```bash
docker compose exec postgres psql -U moviebooking -d moviebooking -c "\dt booking.*" -c "\dt inventory.*" -c "\dt payment.*"
```

#### 4.1.2 Sending events

1. The service saves the change and the event in the same transaction. The event goes to its `outbox_event` table.
2. Every 500 ms, a process sends the pending events to Kafka, oldest first.
3. When Kafka acknowledges the event, the row is deleted.

All three schemas have this table, with the same structure.

<details>
<summary>📋 <b><code>outbox_event</code> columns</b></summary>

| Column | Type | Nullable | Description |
|---|---|---|---|
| `id` | bigint, identity | No | Primary key and sending order |
| `topic` | varchar(255) | No | Destination topic |
| `message_key` | varchar(255) | No | Message key: the booking code |
| `event_type` | varchar(255) | No | Class of the event |
| `payload` | text | No | Event as JSON |
| `created_at` | timestamptz | No | Creation date |
| `failed_at` | timestamptz | Yes | Set if the event can never be sent |

</details>

#### 4.1.3 Validation

The three services use Bean Validation (`spring-boot-starter-validation`) on every input and before saving:

| Where | What happens if something is not valid |
|---|---|
| 🌐 HTTP requests | `booking-service` answers `400` with the list of fields |
| 📨 Kafka events | They are not retried: they go to the `-dlt` topic and change nothing |
| 💾 Entities, before saving | The transaction is rolled back |
| 🔧 Configuration | The service does not start |

#### 4.1.4 Actuator

To expose more endpoints, change `management.endpoints.web.exposure.include`.

> [!CAUTION]
> `seat-inventory-service`, `payment-service` and `showcase-service` have no authentication. Protect them before exposing more Actuator endpoints.

---

### 4.2 booking-service

![booking-service](docs/images/chip-booking.svg) **Port** 9191 · **Schema** `booking`

🎫 The entry point of the saga: it receives the bookings, starts the saga and stores its outcome. It is the only one that accepts bookings.

#### 4.2.1 booking-service endpoints

| Method | Path | Access | Purpose |
|:---:|---|---|---|
| ![POST](docs/images/chip-post.svg) | `/booking-service/bookSeat` | 🔐 HTTP Basic | Creates a booking |
| ![GET](docs/images/chip-get.svg) | `/booking-service/bookings/{reservationId}` | 🔐 HTTP Basic | Returns a booking |
| ![GET](docs/images/chip-get.svg) | `/swagger-ui.html` | 🌐 Public | Interactive documentation |
| ![GET](docs/images/chip-get.svg) | `/v3/api-docs` | 🌐 Public | OpenAPI specification as JSON |
| ![GET](docs/images/chip-get.svg) | `/actuator/health` | 🌐 Public | Health of the service and its database |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/liveness` | 🌐 Public | Probe: the process is alive |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/readiness` | 🌐 Public | Probe: it can receive traffic |
| ![GET](docs/images/chip-get.svg) | `/actuator/info` | 🌐 Public | Service and Java versions |
| ![GET](docs/images/chip-get.svg) | `/actuator` | 🔐 HTTP Basic | Index of the Actuator endpoints |

The credentials are `BOOKING_API_USERNAME` and `BOOKING_API_PASSWORD`.

**➕ Create a booking**

```bash
curl -i -u booking-client:YOUR_PASSWORD -H "Content-Type: application/json" -d '{"showId":"SHOW_101","seatIds":["A1","A2"],"userId":"user-1","amount":1000}' http://localhost:9191/booking-service/bookSeat
```

It answers ![202](docs/images/chip-http-202.svg) *Accepted*, with the lookup address in the `Location` header:

```json
{"reservationId":"0b7c0c3e-6d6a-4a0e-9a52-0d3f5f6f7a11","status":"PENDING","failureReason":null}
```

> [!IMPORTANT]
> `202` means that the request was accepted, **not** that the booking is confirmed.

**🔎 Look up a booking**

```bash
curl -u booking-client:YOUR_PASSWORD http://localhost:9191/booking-service/bookings/RESERVATION_ID
```

It answers ![200](docs/images/chip-http-200.svg) *OK*:

```json
{"reservationId":"0b7c0c3e-6d6a-4a0e-9a52-0d3f5f6f7a11","status":"FAILED","failureReason":"PAYMENT_DECLINED"}
```

**🚨 Errors**

They follow the *Problem Details* format (RFC 9457), with an `errorCode` property. The exception is 401, which uses the error format of Spring Boot, without `errorCode`. Validation messages follow the language of the `Accept-Language` header.

| Code | `errorCode` | Cause |
|:---:|---|---|
| ![400](docs/images/chip-http-400.svg) | `VALIDATION_FAILED` | A field breaks its rules, or `reservationId` is not a UUID. `errors` says which ones |
| ![400](docs/images/chip-http-400.svg) | `MALFORMED_REQUEST` | The body is missing or is not valid JSON, or `amount` is missing or is not a number |
| ![401](docs/images/chip-http-401.svg) | n/a | Missing or wrong credentials |
| ![404](docs/images/chip-http-404.svg) | `BOOKING_NOT_FOUND` | The booking does not exist |
| ![405](docs/images/chip-http-405.svg) | `METHOD_NOT_ALLOWED` | The path does not support that method |
| Others | The name of the HTTP status | The ones Spring detects, such as `UNSUPPORTED_MEDIA_TYPE` (415) without `Content-Type: application/json` |
| ![500](docs/images/chip-http-500.svg) | `INTERNAL_ERROR` | Unexpected failure: the details are in the log |

```json
{"title":"Bad Request","status":400,"detail":"Some fields are not valid","errorCode":"VALIDATION_FAILED","errors":[{"field":"amount","message":"must be greater than 0"}]}
```

**🎬 Scenarios to try**

| Scenario | Show | Seat | Amount | Result |
|---|---|:---:|:---:|---|
| ✅ Successful booking | `SHOW_202` | `B2` | 1000 | ![CONFIRMED](docs/images/chip-confirmed.svg) |
| 💸 Payment declined (the limit is 2000) | `SHOW_101` | `A5` | 5000 | ![FAILED](docs/images/chip-failed.svg) `PAYMENT_DECLINED` |
| 🚫 Seat already taken | `SHOW_101` | `A4` | 1000 | ![FAILED](docs/images/chip-failed.svg) `SEATS_UNAVAILABLE` |
| ❓ Seat that does not exist | `SHOW_101` | `Z9` | 1000 | ![FAILED](docs/images/chip-failed.svg) `SEATS_UNAVAILABLE` |

#### 4.2.2 booking-service events

| Direction | Topic | Event | Effect |
|:---:|---|---|---|
| ![PUBLISHES](docs/images/chip-publishes.svg) | `movie-booking-events` | `BookingCreatedEvent` | Starts the saga |
| ![CONSUMES](docs/images/chip-consumes.svg) | `seat-reserved-topic` | `SeatReservationEvent` | Confirms the booking or marks it as failed |

#### 4.2.3 booking-service validation

1. **Body of `POST /booking-service/bookSeat`**

   | Field | Type | Required | Rules |
   |---|---|:---:|---|
   | `showId` | text | ✅ | Up to 64 characters |
   | `seatIds` | list of texts | ✅ | 1 to 10 seats, up to 16 characters each. Duplicates are dropped |
   | `userId` | text | ✅ | Up to 64 characters |
   | `amount` | integer | ✅ | Greater than 0 |

   The service generates the booking code and the date. Any other field is ignored.

2. **Path of `GET /booking-service/bookings/{reservationId}`:** `reservationId` must be a lowercase UUID, like the one returned on creation.

3. **`SeatReservationEvent` event**

   | Field | Required | Rules |
   |---|:---:|---|
   | `bookingId` | ✅ | UUID. If it is not, the message goes straight to the `-dlt` topic |
   | `status` | ✅ | `LOCKED`, `REJECTED`, `CONFIRMED` or `RELEASED` |
   | `amount` | ✅ | Greater than 0 |
   | `reason` | Depends on `status` | Required with `REJECTED` or `RELEASED`; not allowed with the others |

4. **Configuration:** `app.booking.expiration` must be at least 1 second, `app.security.username` and `app.security.password` are required, and both `app.kafka` properties must be greater than 0.

5. **`Booking` entity:** before saving, it checks the required fields, the column lengths, that there is at least one seat and that the amount is greater than 0.

#### 4.2.4 booking-service sequence and states

**Create and look up a booking**

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    actor C as 👤 Client
    box rgba(0, 160, 220, 0.12)
        participant B as 🎫 booking-service
    end
    participant D as 🐘 booking schema
    participant K as 📨 Kafka

    C->>B: POST /booking-service/bookSeat
    alt No valid credentials
        B-->>C: 401
    else Some field is not valid
        B-->>C: 400 VALIDATION_FAILED
    else Valid request
        B->>D: Saves booking PENDING, booking_seat and outbox_event
        Note over B,D: A single transaction
        B-->>C: 202 PENDING and Location header
        B->>D: Reads outbox_event every 500 ms
        B->>K: BookingCreatedEvent
        B->>D: Deletes the sent event
    end

    C->>B: GET /booking-service/bookings/{reservationId}
    B->>D: Searches by booking_id
    alt Found
        B-->>C: 200 with status and reason
    else Not found
        B-->>C: 404 BOOKING_NOT_FOUND
    end
```

**Receive the outcome of the saga**

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    participant K as 📨 Kafka
    box rgba(0, 160, 220, 0.12)
        participant B as 🎫 booking-service
    end
    participant D as 🐘 booking schema

    K->>B: SeatReservationEvent
    alt Invalid event
        B->>K: Moves it to seat-reserved-topic-dlt
    else Valid event
        alt LOCKED
            Note over B: Does nothing, the payment is pending
        else CONFIRMED, REJECTED or RELEASED
            B->>D: Searches for the booking
            alt Not found or no longer PENDING
                Note over B: Ignores the event
            else CONFIRMED
                B->>D: Status CONFIRMED
            else REJECTED or RELEASED
                B->>D: Status FAILED with its reason
            end
        end
    end
```

**`booking` states.** A finished booking never changes again.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING: request accepted
    PENDING --> CONFIRMED: CONFIRMED event
    PENDING --> FAILED: REJECTED or RELEASED event
    CONFIRMED --> [*]
    FAILED --> [*]
    classDef waiting fill:#b45309,color:#fff,stroke:#78350f
    classDef good fill:#15803d,color:#fff,stroke:#14532d
    classDef bad fill:#b91c1c,color:#fff,stroke:#7f1d1d
    classDef neutral fill:#4b5563,color:#fff,stroke:#1f2937
    classDef refund fill:#7e22ce,color:#fff,stroke:#581c87
    class PENDING waiting
    class CONFIRMED good
    class FAILED bad
```

#### 4.2.5 booking-service data model

```mermaid
erDiagram
    booking ||--|{ booking_seat : contains
    booking {
        uuid booking_id PK
        varchar(64) show_id
        varchar(64) user_id
        bigint amount
        varchar(20) status
        varchar(30) failure_reason
        timestamptz created_at
        timestamptz expires_at
        timestamptz updated_at
        bigint version
    }
    booking_seat {
        uuid booking_id PK, FK
        varchar(16) seat_number PK
    }
    outbox_event {
        bigint id PK
        varchar(255) topic
        varchar(255) message_key
        varchar(255) event_type
        text payload
        timestamptz created_at
        timestamptz failed_at
    }
```

1. **`booking`**: one row per booking.
2. **`booking_seat`**: requested seats. A seat is never repeated within a booking.
3. **`outbox_event`**: events waiting to be sent, see [4.1.2](#412-sending-events).

<details>
<summary>📋 <b><code>booking</code> columns</b></summary>

| Column | Type | Nullable | Description |
|---|---|---|---|
| `booking_id` | uuid | No | Primary key: the booking code. It is the `reservationId` of the API |
| `show_id` | varchar(64) | No | Show |
| `user_id` | varchar(64) | No | User who books |
| `amount` | bigint | No | Amount in whole credits, greater than 0 |
| `status` | varchar(20) | No | `PENDING`, `CONFIRMED` or `FAILED` |
| `failure_reason` | varchar(30) | Yes | `SEATS_UNAVAILABLE`, `PAYMENT_DECLINED` or `BOOKING_EXPIRED`. Set only if the status is `FAILED` |
| `created_at` | timestamptz | No | Creation date |
| `expires_at` | timestamptz | No | Deadline of the saga |
| `updated_at` | timestamptz | No | When it was confirmed or failed. Until then, the creation date |
| `version` | bigint | No | Optimistic locking |

</details>

<details>
<summary>📋 <b><code>booking_seat</code> columns</b></summary>

| Column | Type | Nullable | Description |
|---|---|---|---|
| `booking_id` | uuid | No | Primary key and foreign key to `booking` |
| `seat_number` | varchar(16) | No | Primary key: seat number |

</details>

---

### 4.3 seat-inventory-service

![seat-inventory-service](docs/images/chip-inventory.svg) **Port** 9292 · **Schema** `inventory`

💺 It holds, sells and releases seats, and decides the outcome of the saga. Seats change through Kafka events, when a booking expires and when the demo is replenished. Its API is read-only.

#### 4.3.1 seat-inventory-service endpoints

| Method | Path | Access | Purpose |
|:---:|---|---|---|
| ![GET](docs/images/chip-get.svg) | `/seat-inventory-service/shows/{showId}/seats` | 🌐 Public | Seats of a show and the status of each one |
| ![GET](docs/images/chip-get.svg) | `/actuator/health` | 🌐 Public | Health of the service and its database |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/liveness` | 🌐 Public | Probe: the process is alive |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/readiness` | 🌐 Public | Probe: it can receive traffic |
| ![GET](docs/images/chip-get.svg) | `/actuator/info` | 🌐 Public | Service and Java versions |
| ![GET](docs/images/chip-get.svg) | `/actuator` | 🌐 Public | Index of the Actuator endpoints |

```bash
curl http://localhost:9292/seat-inventory-service/shows/SHOW_101/seats
```

The response has every seat of the show. This example is shortened:

```json
{
  "showId": "SHOW_101",
  "seats": [
    { "seatNumber": "A1", "status": "AVAILABLE" },
    { "seatNumber": "A3", "status": "LOCKED" },
    { "seatNumber": "A4", "status": "RESERVED" }
  ]
}
```

1. It does not say which booking holds each seat.
2. It is a snapshot: an `AVAILABLE` seat can be taken right after. The saga decides, when it holds the seat.
3. If the show does not exist or has no seats it answers `404`, with `SHOW_NOT_FOUND` in `errorCode`.

#### 4.3.2 seat-inventory-service events

| Direction | Topic | Event | Effect |
|:---:|---|---|---|
| ![CONSUMES](docs/images/chip-consumes.svg) | `movie-booking-events` | `BookingCreatedEvent` | Holds all the seats or none of them |
| ![CONSUMES](docs/images/chip-consumes.svg) | `payment-events` | `BookingPaymentEvent` | Sells the seats or releases them |
| ![PUBLISHES](docs/images/chip-publishes.svg) | `seat-reserved-topic` | `SeatReservationEvent` | Announces every change: ![LOCKED](docs/images/chip-locked.svg) ![REJECTED](docs/images/chip-rejected.svg) ![CONFIRMED](docs/images/chip-confirmed.svg) ![RELEASED](docs/images/chip-released.svg) |

#### 4.3.3 seat-inventory-service validation

1. **`BookingCreatedEvent` event**

   | Field | Required | Rules |
   |---|:---:|---|
   | `bookingId` | ✅ | UUID. If it is not, the message goes straight to the `-dlt` topic |
   | `userId` | ✅ | Up to 64 characters |
   | `showId` | ✅ | Up to 64 characters |
   | `seatIds` | ✅ | At least one seat, up to 16 characters each |
   | `amount` | ✅ | Greater than 0 |
   | `expiresAt` | ✅ | Deadline of the saga. If it has already passed, the booking is rejected with `BOOKING_EXPIRED` |

2. **`BookingPaymentEvent` event**

   | Field | Required | Rules |
   |---|:---:|---|
   | `bookingId` | ✅ | UUID. If it is not, the message goes straight to the `-dlt` topic |
   | `paymentCompleted` | ✅ | `true` if charged, `false` if declined |
   | `amount` | ✅ | Greater than 0 |

3. **Configuration:** both `app.kafka` properties must be greater than 0. The `app.demo-seats` ones are required, although the list of shows can be empty.

4. **`Seat` and `SeatReservation` entities:** before saving, they check the required fields and the column lengths. `SeatReservation` also requires an amount greater than 0.

#### 4.3.4 seat-inventory-service sequence and states

**Hold the seats**

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    participant K as 📨 Kafka
    box rgba(228, 24, 110, 0.08)
        participant S as 💺 seat-inventory-service
    end
    participant D as 🐘 inventory schema

    K->>S: BookingCreatedEvent
    alt Invalid event
        S->>K: Moves it to movie-booking-events-dlt
    else The booking was already processed
        Note over S: Ignores the duplicate event
    else New booking
        alt Already expired
            S->>D: seat_reservation REJECTED (BOOKING_EXPIRED)
        else Still valid
            S->>D: Locks the rows of the requested seats
            alt All of them are AVAILABLE
                S->>D: Seats LOCKED and seat_reservation LOCKED
            else Some do not exist or are taken
                S->>D: seat_reservation REJECTED (SEATS_UNAVAILABLE)
            end
        end
        S->>D: Saves outbox_event in the same transaction
        S->>K: SeatReservationEvent LOCKED or REJECTED
    end
```

**Close the booking, by payment or by expiry**

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    participant K as 📨 Kafka
    box rgba(228, 24, 110, 0.08)
        participant S as 💺 seat-inventory-service
    end
    participant D as 🐘 inventory schema

    K->>S: BookingPaymentEvent
    alt Invalid event
        S->>K: Moves it to payment-events-dlt
    else The booking does not exist or is no longer LOCKED
        Note over S: Ignores the event
    else Payment approved
        S->>D: Seats RESERVED, reservation CONFIRMED and outbox_event
        S->>K: SeatReservationEvent CONFIRMED
    else Payment declined
        S->>D: Seats AVAILABLE, reservation RELEASED and outbox_event
        S->>K: SeatReservationEvent RELEASED (PAYMENT_DECLINED)
    end

    loop Every 5 seconds
        S->>D: Searches for expired LOCKED reservations
        opt There are some, in batches of 50
            S->>D: Seats AVAILABLE, reservation RELEASED and outbox_event
            S->>K: SeatReservationEvent RELEASED (BOOKING_EXPIRED)
        end
    end
```

**`seat_reservation` states.** Only a `LOCKED` reservation can change, so payment and expiry are never both applied.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> LOCKED: seats held
    [*] --> REJECTED: not available or expired
    LOCKED --> CONFIRMED: payment approved
    LOCKED --> RELEASED: payment declined or expired
    classDef waiting fill:#b45309,color:#fff,stroke:#78350f
    classDef good fill:#15803d,color:#fff,stroke:#14532d
    classDef bad fill:#b91c1c,color:#fff,stroke:#7f1d1d
    classDef neutral fill:#4b5563,color:#fff,stroke:#1f2937
    classDef refund fill:#7e22ce,color:#fff,stroke:#581c87
    class LOCKED waiting
    class CONFIRMED good
    class REJECTED bad
    class RELEASED neutral
```

**States of a seat in `seat_inventory`**

| Status | Meaning |
|---|---|
| ![AVAILABLE](docs/images/chip-available.svg) | Free |
| ![LOCKED](docs/images/chip-locked.svg) | Held while the payment is processed |
| ![RESERVED](docs/images/chip-reserved.svg) | Sold |

**Demo replenishment.** The three demo shows only have three free seats each. To keep them from running out, the ones that a booking buys go back to `AVAILABLE` after two minutes, as long as the deadline of the booking has passed too.

1. The booking stays `CONFIRMED` and no event is published, because its saga is already over.
2. It only affects the shows in `app.demo-seats.show-ids`. The seats that the demo loads as already taken do not change.
3. An empty `DEMO_SHOW_IDS` turns it off.

> [!CAUTION]
> Leave `DEMO_SHOW_IDS` empty if you sell real tickets for shows with those identifiers: a replenished seat can be sold again.

#### 4.3.5 seat-inventory-service data model

```mermaid
erDiagram
    show ||--o{ seat_inventory : has
    seat_reservation |o--o{ seat_inventory : holds
    show {
        varchar(64) show_id PK
        varchar(64) theater_id
        varchar(64) screen_id
    }
    seat_reservation {
        uuid booking_id PK
        varchar(64) show_id
        bigint amount
        varchar(16) status
        varchar(32) failure_reason
        timestamptz expires_at
        timestamptz created_at
        timestamptz updated_at
    }
    seat_inventory {
        bigint id PK
        varchar(64) show_id UK, FK
        varchar(16) seat_number UK
        varchar(16) status
        uuid current_booking_id FK
        timestamptz updated_at
    }
    outbox_event {
        bigint id PK
        varchar(255) topic
        varchar(255) message_key
        varchar(255) event_type
        text payload
        timestamptz created_at
        timestamptz failed_at
    }
```

1. **`show`**: each show, with its theater and its screen.
2. **`seat_inventory`**: one row per seat of each show. The pair `show_id` and `seat_number` is unique.
3. **`seat_reservation`**: outcome of each booking, including the rejected ones. It prevents processing the same event twice.
4. **`outbox_event`**: events waiting to be sent, see [4.1.2](#412-sending-events).

> [!NOTE]
> To add seats with SQL, create the show in `show` first. The seats that the demo loads as taken belong to bookings that expire in the year 9999, so they are never released.

<details>
<summary>📋 <b><code>show</code> columns</b></summary>

| Column | Type | Nullable | Description |
|---|---|---|---|
| `show_id` | varchar(64) | No | Primary key: show |
| `theater_id` | varchar(64) | No | Theater |
| `screen_id` | varchar(64) | No | Screen |

</details>

<details>
<summary>📋 <b><code>seat_inventory</code> columns</b></summary>

| Column | Type | Nullable | Description |
|---|---|---|---|
| `id` | bigint, identity | No | Primary key |
| `show_id` | varchar(64) | No | Show. Foreign key to `show` |
| `seat_number` | varchar(16) | No | Seat number |
| `status` | varchar(16) | No | `AVAILABLE`, `LOCKED` (held) or `RESERVED` (sold) |
| `current_booking_id` | uuid | Yes | Booking that holds it. Foreign key to `seat_reservation`. Null only if it is `AVAILABLE` |
| `updated_at` | timestamptz | No | Last change |

</details>

<details>
<summary>📋 <b><code>seat_reservation</code> columns</b></summary>

| Column | Type | Nullable | Description |
|---|---|---|---|
| `booking_id` | uuid | No | Primary key: the booking code |
| `show_id` | varchar(64) | No | Requested show. It is not a foreign key: a booking of a show that does not exist is also stored, as rejected |
| `amount` | bigint | No | Amount in whole credits, greater than 0 |
| `status` | varchar(16) | No | `LOCKED`, `REJECTED`, `CONFIRMED` or `RELEASED` |
| `failure_reason` | varchar(32) | Yes | Set only if it is `REJECTED` or `RELEASED` |
| `expires_at` | timestamptz | No | When the seats are released if they are not paid for |
| `created_at`, `updated_at` | timestamptz | No | Dates of creation and last change |

</details>

Additional indexes, both partial:

1. `ix_seat_inventory_booking`: seats held by each booking.
2. `ix_seat_reservation_expiry`: expiry of the `LOCKED` reservations.

---

### 4.4 payment-service

![payment-service](docs/images/chip-payment.svg) **Port** 9393 · **Schema** `payment`

💳 It charges and refunds through a simulated gateway that declines amounts over 2000. It has no business API: it works only with Kafka events.

#### 4.4.1 payment-service endpoints

| Method | Path | Access | Purpose |
|:---:|---|---|---|
| ![GET](docs/images/chip-get.svg) | `/actuator/health` | 🌐 Public | Health of the service and its database |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/liveness` | 🌐 Public | Probe: the process is alive |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/readiness` | 🌐 Public | Probe: it can receive traffic |
| ![GET](docs/images/chip-get.svg) | `/actuator/info` | 🌐 Public | Service and Java versions |
| ![GET](docs/images/chip-get.svg) | `/actuator` | 🌐 Public | Index of the Actuator endpoints |

```bash
curl http://localhost:9393/actuator/health
```

#### 4.4.2 payment-service events

| Direction | Topic | Event | Effect |
|:---:|---|---|---|
| ![CONSUMES](docs/images/chip-consumes.svg) | `seat-reserved-topic` | `SeatReservationEvent` | Charges on ![LOCKED](docs/images/chip-locked.svg); refunds or prevents the charge on ![RELEASED](docs/images/chip-released.svg) |
| ![PUBLISHES](docs/images/chip-publishes.svg) | `payment-events` | `BookingPaymentEvent` | Announces whether the charge was approved. Refunds are not announced |

#### 4.4.3 payment-service validation

1. **`SeatReservationEvent` event**

   | Field | Required | Rules |
   |---|:---:|---|
   | `bookingId` | ✅ | UUID. If it is not, the message goes straight to the `-dlt` topic |
   | `status` | ✅ | `LOCKED`, `REJECTED`, `CONFIRMED` or `RELEASED` |
   | `amount` | ✅ | Greater than 0 |
   | `reason` | Depends on `status` | Required with `REJECTED` or `RELEASED`; not allowed with the others |

2. **Configuration:** both `app.kafka` properties must be greater than 0.

3. **`Payment` entity:** before saving, it checks the required fields and that the amount is greater than 0.

#### 4.4.4 payment-service sequence and states

**Charge and refund**

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    participant K as 📨 Kafka
    box rgba(255, 208, 0, 0.13)
        participant P as 💳 payment-service
    end
    participant D as 🐘 payment schema

    K->>P: SeatReservationEvent
    alt Invalid event
        P->>K: Moves it to seat-reserved-topic-dlt
    else LOCKED
        alt The booking already has a payment
            Note over P: Does not charge again
        else Amount up to 2000
            P->>D: Saves payment COMPLETED and outbox_event
            P->>K: BookingPaymentEvent approved
        else Amount over 2000
            P->>D: Saves payment DECLINED and outbox_event
            P->>K: BookingPaymentEvent declined
        end
    else RELEASED
        alt The payment is COMPLETED
            P->>D: Status REFUNDED
        else There is no payment yet
            P->>D: Saves payment CANCELLED, which prevents a late charge
        else The payment has another status
            Note over P: Nothing to refund
        end
    else CONFIRMED or REJECTED
        Note over P: Does nothing
    end
```

**`payment` states**

```mermaid
stateDiagram-v2
    direction LR
    [*] --> COMPLETED: amount up to 2000
    [*] --> DECLINED: amount over 2000
    [*] --> CANCELLED: released before the charge
    COMPLETED --> REFUNDED: booking released
    classDef waiting fill:#b45309,color:#fff,stroke:#78350f
    classDef good fill:#15803d,color:#fff,stroke:#14532d
    classDef bad fill:#b91c1c,color:#fff,stroke:#7f1d1d
    classDef neutral fill:#4b5563,color:#fff,stroke:#1f2937
    classDef refund fill:#7e22ce,color:#fff,stroke:#581c87
    class COMPLETED good
    class DECLINED bad
    class CANCELLED neutral
    class REFUNDED refund
```

| Status | Meaning |
|---|---|
| ![COMPLETED](docs/images/chip-completed.svg) | Charged |
| ![DECLINED](docs/images/chip-declined.svg) | The gateway declined the amount |
| ![REFUNDED](docs/images/chip-refunded.svg) | Charged and later refunded |
| ![CANCELLED](docs/images/chip-cancelled.svg) | The booking was released before the charge; prevents a late one |

#### 4.4.5 payment-service data model

```mermaid
erDiagram
    payment {
        uuid booking_id PK
        bigint amount
        varchar(20) status
        timestamptz created_at
        timestamptz updated_at
    }
    outbox_event {
        bigint id PK
        varchar(255) topic
        varchar(255) message_key
        varchar(255) event_type
        text payload
        timestamptz created_at
        timestamptz failed_at
    }
```

1. **`payment`**: at most one payment per booking.
2. **`outbox_event`**: events waiting to be sent, see [4.1.2](#412-sending-events).

<details>
<summary>📋 <b><code>payment</code> columns</b></summary>

| Column | Type | Nullable | Description |
|---|---|---|---|
| `booking_id` | uuid | No | Primary key: the booking code |
| `amount` | bigint | No | Amount in whole credits, greater than 0 |
| `status` | varchar(20) | No | `COMPLETED`, `DECLINED`, `REFUNDED` or `CANCELLED` (released before the charge) |
| `created_at`, `updated_at` | timestamptz | No | Dates of creation and last change |

</details>

---

### 4.5 showcase-service

![showcase-service](docs/images/chip-showcase.svg) **Port** 9494 · **No database**

🎨 Web page where a visitor books a seat and watches the saga step by step. It is built with Thymeleaf templates and a small script that only sets the pace. The page is in Spanish, and its original design is explained (also in Spanish) in [mockups](mockups/README.md).

#### 4.5.1 showcase-service endpoints

| Method | Path | Purpose |
|:---:|---|---|
| ![GET](docs/images/chip-get.svg) | `/` | Movies |
| ![GET](docs/images/chip-get.svg) | `/shows/{showId}` | Seats and choice of ending (`?ending=SUCCESS`, `DECLINED`, `TAKEN` or `OUTAGE`) |
| ![POST](docs/images/chip-post.svg) | `/bookings` | Requests the booking and redirects to its saga |
| ![GET](docs/images/chip-get.svg) | `/bookings/{bookingId}` | The saga. Without JavaScript, its links move through it (`?step=2`) |
| ![GET](docs/images/chip-get.svg) | `/bookings/{bookingId}/steps/{step}` | HTML fragment of one step |
| ![GET](docs/images/chip-get.svg) | `/bookings/{bookingId}/events` | Tells the browser about each new step (Server-Sent Events) |
| ![GET](docs/images/chip-get.svg) | `/bookings/{bookingId}/result` | Outcome and what each service stored. While the saga is running, it redirects to it |
| ![GET](docs/images/chip-get.svg) | `/actuator/health`, `/actuator/info` | Health and version of the service |

All of them are public. An unknown show or booking answers `404`, invalid seats `400` and a stopped service `503`, always with an error page.

#### 4.5.2 How it shows the saga

```mermaid
sequenceDiagram
    autonumber
    actor V as 🧑 Visitor
    participant W as 🎨 showcase-service
    box rgba(228, 24, 110, 0.08)
        participant S as 💺 seat-inventory-service
    end
    box rgba(0, 160, 220, 0.12)
        participant B as 🎫 booking-service
    end
    participant K as 📨 Kafka
    V->>W: Chooses a movie
    W->>S: GET /seat-inventory-service/shows/{showId}/seats
    S-->>W: Status of each seat
    W-->>V: Seat map
    V->>W: Books some seats
    W->>S: Checks that they exist
    S-->>W: Status of each seat
    W->>B: POST /booking-service/bookSeat, with credentials and price
    B-->>W: 202 and booking code
    W-->>V: Page of the saga
    loop Every event of the three topics
        K-->>W: BookingCreated, SeatReservation or BookingPayment
        W-->>V: There is a new step
    end
    W->>B: GET /booking-service/bookings/{id}
    B-->>W: CONFIRMED or FAILED
    W-->>V: Last step
```

1. **It takes no part in the saga.** It uses the APIs of the other services and listens to the events, but it publishes nothing to Kafka, and they do not know it exists. If it cannot read an event, it logs it and moves on: it does not send it to the `-dlt` topics.
2. **One Kafka group per instance** (`showcase-` and a random identifier), because each one needs every event. It starts at the latest ones: it does not show bookings made before it started.
3. **The last step is looked up**, because `booking-service` publishes no event when it closes the booking.
4. **In slow motion.** The real saga takes a few seconds. The page shows the real events at one step every 2.6 seconds, and can be paused or moved by hand.
5. **The server sets the price**: 1000 credits per seat. The browser only sends the show and the seats, which are checked, and whether the simulated ending was chosen.
6. **The seats are the ones in the inventory.** They are read when each page is opened, so two visitors can choose the same one: the saga decides who gets it. The movie titles belong to `showcase-service`.
7. **Without the inventory**, the list of movies is shown without the number of free seats. The seat map and the booking answer `503`.

#### 4.5.3 The four endings

| Ending | What is requested | Real? |
|---|---|:---:|
| It goes well (*Sale bien*) | Two free seats, or one if there are no more: up to 2000 credits | ✅ |
| The payment is declined (*El pago se rechaza*) | Three free seats: 3000 credits, over the limit of the gateway | ✅ |
| The seat is taken (*La butaca está ocupada*) | A seat that was already sold | ✅ |
| Payments does not answer (*Pagos no responde*) | One free seat, with `payment-service` stopped | 🎭 Simulated |

The last one is simulated, and the page says so, because a visitor should not stop a service that the others are using.

If a show does not have enough seats for an ending, that ending is disabled until they are replenished. The result page suggests the next ending in a show where it is possible.

---

## 5. 🔧 Configuration

### 5.1 Environment variables

Each service reads them from the environment or from the `.env` file. The environment takes precedence.

| Variable | Default | Purpose |
|---|---|---|
| `DB_PASSWORD` | 🔴 required | PostgreSQL password |
| `BOOKING_API_PASSWORD` | 🔴 required | Booking API password |
| `BOOKING_API_USERNAME` | `booking-client` | Booking API user |
| `BOOKING_API_URL` | `http://localhost:9191` | Address of `booking-service` for the web page |
| `INVENTORY_API_URL` | `http://localhost:9292` | Address of `seat-inventory-service` for the web page |
| `DB_HOST` | `localhost` | PostgreSQL server |
| `DB_PORT` | `5433` | PostgreSQL port. It is not 5432 so it does not clash with a local installation |
| `DB_NAME` | `moviebooking` | Database |
| `DB_USERNAME` | `moviebooking` | PostgreSQL user |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka brokers |
| `FLYWAY_LOCATIONS` | `classpath:db/migration,classpath:db/demo` | Remove `db/demo` to skip the demo seats; it does not delete the ones already loaded. The web page needs those three shows |
| `DEMO_SHOW_IDS` | `SHOW_101,SHOW_202,SHOW_303` | Shows whose sold seats become free again. If it is empty, none are replenished |

### 5.2 Application properties

| Property | Default | Purpose |
|---|:---:|---|
| `app.booking.expiration` | `2m` | Deadline of the saga: the seats are released after it. The texts and the simulated ending of the web page always say two minutes |
| `app.reservation.expiry-check-interval` | `5s` | How often expired reservations are searched for |
| `app.demo-seats.sold-for` | `2m` | How long a demo seat stays sold |
| `app.demo-seats.check-interval` | `10s` | How often demo seats to replenish are searched for |
| `app.outbox.poll-interval` | `500ms` | How often events are sent to Kafka |
| `app.kafka.partitions` | `3` | Partitions of each topic |
| `app.kafka.replication-factor` | `1` | Replicas of each topic; raise it outside local environments |
| `app.showcase.seat-price` | `1000` | Price of each seat on the web page |
| `app.showcase.payment-limit` | `2000` | Gateway limit that the web page explains; it does not change the one in `payment-service` |
| `app.showcase.outcome-check-interval` | `500ms` | How often the web page looks up the outcome of a saga |

> [!NOTE]
> `showcase-service` keeps all its configuration in its own `application.yml`. The shared configuration of the others is in [saga-defaults.yml](shared/movie-booking-commons/src/main/resources/saga-defaults.yml). Its values take precedence over the `application.yml` of each service, so change them there or with environment variables. Change `app.kafka` in both files: every service declares the topics, and the first one to start sets their replicas.

---

## 6. 🔁 Reliability and operations

### 6.1 Guarantees

| # | Problem | Solution |
|:---:|---|---|
| 1 | 💥 The service crashes between saving to the database and publishing to Kafka | Transactional outbox: the event is saved in the same transaction as the change, and a process sends it later. If the crash comes right after sending it, it is sent again: see row 2 |
| 2 | 👯 Kafka delivers a message twice | Consumers are idempotent: each service keeps the state of every booking and ignores duplicates |
| 3 | 🏁 Two people ask for the same seat at the same time | Row locks in PostgreSQL and a unique constraint per show and seat |
| 4 | ⏰ Payments does not respond and the saga is left halfway | The booking expires: the seats are released and any charge is refunded. If inventory is the one that does not respond, see [8](#8--known-limitations) |
| 5 | 🔌 The database is not available | The consumer retries until it is back, without losing the message or its order |
| 6 | 🧨 A message cannot be read, is not valid or cannot be processed | It goes to the `-dlt` topic and the partition keeps moving |

### 6.2 Retries

| Error while consuming | Retries | Afterwards |
|---|---|---|
| Database not available or lock conflict | Unlimited, waiting 1 to 10 seconds | Continues where it was |
| Message that cannot be read or fails its validation | None | Goes to the `-dlt` |
| Any other | 3, one per second | Goes to the `-dlt` |

The first case stops the partition on purpose: moving on to the next message would break the order.

### 6.3 Concurrency and scaling

1. **Consumers.** Each service of the saga has its own Kafka group (`movie-booking-group`, `seat-event-group` and `payment-event-group`) and each topic has three partitions, so more than three instances per service do not add parallelism. Do not rename a group: Kafka would deliver every stored event to it again.
2. **Outbox.** In each service only one instance sends at a time, thanks to a PostgreSQL advisory lock. This preserves the order and limits the throughput: up to 100 events per cycle, one after another.
3. **Seats.** They are always locked in `id` order, which prevents deadlocks.
4. **Expiry.** Several instances can run the process at once: it uses `FOR UPDATE SKIP LOCKED` and batches of 50 reservations.
5. **Bookings.** `booking` uses optimistic locking with the `version` column.
6. **Web page.** `showcase-service` keeps the latest 1000 sagas in memory. It is meant to run as a single instance.

### 6.4 Events that do not fit in Kafka

An outbox event that can never be sent (because of its size, for example) does not block the others: it is logged at `ERROR` level and stays in the service's `outbox_event` table with the date in `failed_at`. Its saga is left halfway until it is sent.

1. **Find it** in the schema of the service: `booking`, `inventory` or `payment`.

   ```bash
   docker compose exec postgres psql -U moviebooking -d moviebooking -c "SELECT id, topic, message_key, failed_at FROM booking.outbox_event WHERE failed_at IS NOT NULL"
   ```

2. **Fix the cause.** The log of the service explains it, with the same `id`.

3. **Send it again** by removing the date. Replace `ID` with its own:

   ```bash
   docker compose exec postgres psql -U moviebooking -d moviebooking -c "UPDATE booking.outbox_event SET failed_at = NULL WHERE id = ID"
   ```

### 6.5 Messages in a -dlt topic

> [!WARNING]
> A message in a `-dlt` points to a data or programming error, and **leaves its saga halfway** until the cause is fixed and the message is published again. That is why these topics never expire. Monitor them.

| Topic | Event | What is left pending |
|---|:---:|---|
| `movie-booking-events-dlt` | any | The booking stays `PENDING`, with no seats held and no charge |
| `payment-events-dlt` | any | When the booking expires, the seats are released and the charge is refunded |
| `seat-reserved-topic-dlt` | ![LOCKED](docs/images/chip-locked.svg) | When the booking expires, the seats are released, with no charge |
| `seat-reserved-topic-dlt` | ![CONFIRMED](docs/images/chip-confirmed.svg) | The booking stays `PENDING` although it is charged and its seats are sold |
| `seat-reserved-topic-dlt` | ![REJECTED](docs/images/chip-rejected.svg) | The booking stays `PENDING`, with no seats and no charge |
| `seat-reserved-topic-dlt` | ![RELEASED](docs/images/chip-released.svg) | The refund is missing, or the booking stays `PENDING` |

To recover a message:

1. **Look at it**, with its key and its headers, which include the error. Leave with Ctrl+C:

   ```bash
   docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic seat-reserved-topic-dlt --from-beginning --formatter-property print.key=true --formatter-property print.headers=true
   ```

2. **Fix the cause**, in the data or in the code.

3. **Open the producer** on the original topic:

   ```bash
   docker compose exec kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic seat-reserved-topic --reader-property parse.headers=true --reader-property parse.key=true --reader-property "headers.delimiter=|" --reader-property "key.separator=|"
   ```

4. **Type the message on one line**, with the original `__TypeId__` header, key and content. Without that header it cannot be read. Press Enter to send it and leave with Ctrl+C:

   ```text
   __TypeId__:com.bigfito.events.SeatReservationEvent|BOOKING_CODE|{"bookingId":"BOOKING_CODE","status":"RELEASED","amount":1000,"reason":"BOOKING_EXPIRED"}
   ```

Repeating a message is safe: the services that already processed it ignore it.

---

## 7. 🧪 Tests

```bash
mvn verify
```

All you need is Docker running: the integration tests create their own PostgreSQL and Kafka with Testcontainers. Stop the services you started from their JARs first.

`DatabaseOutageIntegrationTest` really stops PostgreSQL to check guarantee 5 of [6.1](#61-guarantees). That is why the tests of `payment-service` take longer and their log shows connection errors: they are expected.

GitHub Actions repeats these tests on Linux with every push to `main` and every pull request, as [ci.yml](.github/workflows/ci.yml) says. It also reviews the documentation: links, tables, unused images and that both READMEs match. It does not check external links nor that the diagrams render. To run that review on your machine, with Python 3:

```bash
python .github/scripts/check_docs.py
```

---

## 8. 🚧 Known limitations

1. 💰 The API client sends the amount, and it is not checked against a price. The web page does set it on the server.
2. 🪪 The API uses a single technical credential: it does not check that `userId` belongs to the caller.
3. 💳 The payment gateway is a simulation. A real one would also need an idempotency key in the call to the provider.
4. 📮 Nothing monitors the `-dlt` topics automatically: an alert on them is the natural next step.
5. 🐘 The three services share a PostgreSQL instance and user. Outside local environments, use one user per service with access only to its own schema.
6. 🧱 The local Kafka does not allow deleting topics: with the data in a Windows folder, doing so stops the broker and it does not start again.
7. 🏠 Kafka and PostgreSQL run locally with a single node and without encryption.
8. 🎨 The seat map does not update by itself: it shows the seats as they were when the page was opened. If someone takes a free seat in the meantime, or a sold one is replenished, the saga ends differently from what was chosen.
9. 🌐 The web page does not limit how many bookings a visitor makes. Add a limit before publishing it on the Internet.
10. ⏰ `seat-inventory-service` applies the deadline of a booking. If it is stopped, new bookings stay `PENDING` until it is back and rejects them as expired.

---

## 9. 📄 License

[MIT](LICENSE) © Adolfo Orozco, except for the fragments that come from [saga-choreography](https://github.com/Java-Techie-jt/saga-choreography), by Java Techie, published without a license.
