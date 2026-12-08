# Banking System Management Service

Banking System Management Service is a Java 21 project for managing bank accounts and transfers. It consists of a core banking API and a separate exchange-rate service. The banking API uses Spring Security for authentication and authorization, PostgreSQL for persistence, and Kafka to receive and request exchange rates.

## Technology stack

| Area | Technologies |
| --- | --- |
| Language and runtime | Java 21 |
| Web | Spring Boot 3.2, Spring MVC |
| Security | Spring Security 6, HTTP Basic, BCrypt, method-level `@PreAuthorize` |
| Persistence | Spring Data JPA, Hibernate 6, PostgreSQL 15 |
| Messaging | Apache Kafka in KRaft mode, Spring Kafka, `ReplyingKafkaTemplate` |
| Mapping | MapStruct 1.5 |
| API documentation | OpenAPI 3, Swagger UI with HTTP Basic authentication |
| Build and infrastructure | Gradle 8, Docker, Docker Compose |
| Testing | JUnit 5, Mockito |

## Architecture

The project contains two Spring Boot applications. `bank-system` runs on port 8080 and stores its data in PostgreSQL. `rates-service` runs on port 8081 and exchanges messages with the banking service through Kafka.

```mermaid
flowchart LR
    Bank["bank-system (8080)"]
    Rates["rates-service (8081)"]
    DB["PostgreSQL"]
    Bank --> DB
    Bank -->|"rates.requests"| Rates
    Rates -->|"rates.updates and rates.replies"| Bank
```

### `bank-system`

| Gradle module | Responsibility |
| --- | --- |
| `app` | Spring Boot entry point and configuration for security, Kafka, and OpenAPI |
| `presentation` | REST controllers, DTOs, and presentation-layer mapping |
| `services` | Business logic, transaction boundaries, and `RatesCacheService` |
| `dataAccess` | JPA entities, repositories, and entity mappers |
| `core` | Domain models and exceptions |

### `rates-service`

| Gradle module | Responsibility |
| --- | --- |
| `app` | Spring Boot entry point and scheduling configuration |
| `presentation` | REST layer and global exception handling |
| `service` | `RateGeneratorService` publishes rates and `RateRequestListener` handles incoming requests |
| `domain` | `RateDTO` and domain exceptions |

## How it works

### Authentication and authorization

`JpaUserDetailsService` loads users from PostgreSQL and maps them to a custom `SecurityUser` that contains the user's UUID. `SecurityConfig` enables HTTP Basic authentication, BCrypt password hashing, and method-level authorization.

`@PreAuthorize` checks roles or resource ownership as appropriate. For example, an account's transaction history is available to an administrator or the account owner. Administrators can manage users and view all accounts. Clients can access their own resources. Swagger UI supports HTTP Basic authentication for making API requests.

### Exchange rates over Kafka

1. **Broadcast updates.** Every 10 seconds, `rates-service` publishes current rates to `rates.updates`. `bank-system` consumes those updates and refreshes an in-memory `ConcurrentHashMap` cache. Requests for a fresh rate can be served directly from the cache.
2. **Request and reply.** If the requested rate is missing or more than 15 seconds old, `RatesCacheService` uses `ReplyingKafkaTemplate` to send a request to `rates.requests` and waits up to five seconds for a response. The rate service handles the request with `@KafkaListener` and sends its response to `rates.replies` using `@SendTo`.

```java
ProducerRecord<String, String> record = new ProducerRecord<>("rates.requests", currency);
RequestReplyFuture<String, String, RateDTO> future = replyingTemplate.sendAndReceive(record);
ConsumerRecord<String, RateDTO> response = future.get(5, TimeUnit.SECONDS);
```

### Producer reliability

`rates-service` attaches a `whenComplete` callback to the future returned by `KafkaTemplate.send(...)`. On success, it logs the published rate and the Kafka offset. On failure, it logs the exception. The producer uses `acks: all` for acknowledgments from in-sync replicas and enables idempotence to prevent duplicate writes caused by producer retries.

```yaml
producer:
  acks: all
  retries: 5
  properties:
    enable.idempotence: true
    max.in.flight.requests.per.connection: 5
    delivery.timeout.ms: 30000
    request.timeout.ms: 10000
```

### Transactions and persistence

- Account updates run inside `@Transactional` methods. Read operations use read-only transactions.
- Transfer fees are **0%** between a user's own accounts, **3%** for transfers to friends, and **10%** for other recipients. The service loads the friends list explicitly through `findWithFriendsByUserId`.
- Currency conversion uses rates from `RatesCacheService.getRate(currency)` and performs calculations with `BigDecimal` and `RoundingMode.HALF_UP`.
- Repository methods use `@EntityGraph` to load related data such as friends, account owners, and transactions where needed, avoiding N+1 queries. MapStruct mappers convert between entities, domain objects, and API DTOs.

## API features

- **Users.** Admin-only registration, a `/me` profile endpoint, adding and removing friends, listing friends, and filtering users by gender or hair color.
- **Accounts.** Open accounts, deposit and withdraw funds, transfer funds with fees, view transaction history, and view balances in a supported currency.
- **Exchange rates.** The banking service receives published rates and looks up missing or stale rates through Kafka.

The OpenAPI specification documents operations and error responses through `@Operation` and `@ApiResponses`.

## Run locally

Install Java 21 and Docker with the Docker Compose plugin. From the repository root, start PostgreSQL and Kafka:

```bash
docker compose -f docker/docker-compose.yml up -d
```

From the repository root, start each application in its own terminal:

```bash
./gradlew :rates-service:app:bootRun
```

```bash
./gradlew :bank-system:app:bootRun
```

- Banking API documentation: [Swagger UI](http://localhost:8080/swagger-ui/index.html)
- Exchange-rate service: [http://localhost:8081](http://localhost:8081)

On first startup, a `CommandLineRunner` creates the local demo administrator account. For local testing, sign in with username `admin` and password `admin123`.
