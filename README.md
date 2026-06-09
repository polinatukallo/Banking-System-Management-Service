# Banking System Management Service

Многомодульный банковский сервис с микросервисом курсов валют, построенный на Spring Boot 3 и Kafka. Реализует аутентификацию и метод-уровневую авторизацию (Spring Security), асинхронный обмен сообщениями между сервисами по двум паттернам (broadcast + request-reply), а также продакшен-настройки надёжности Kafka-продюсера.

## Технологический стек

| Слой | Технология |
|---|---|
| Язык / runtime | Java 21 |
| Web / IoC | Spring Boot 3.2, Spring MVC |
| Безопасность | Spring Security 6 (HTTP Basic, BCrypt, method-level `@PreAuthorize`) |
| Persistence | Spring Data JPA, Hibernate 6, PostgreSQL 15 |
| Messaging | Apache Kafka (KRaft), Spring Kafka, `ReplyingKafkaTemplate` |
| Маппинг | MapStruct 1.5 (compile-time) |
| API docs | OpenAPI 3 / Swagger UI (с BasicAuth) |
| Сборка | Gradle 8 (multi-project) |
| Контейнеризация | Docker, Docker Compose |
| Тестирование | JUnit 5, Mockito |

## Архитектура

Два независимых Spring Boot приложения, общающиеся через Kafka:

```
┌────────────────────┐       rates.updates (broadcast)        ┌────────────────────┐
│                    │  ◀──────────────────────────────────── │                    │
│   bank-system      │                                        │   rates-service    │
│   (port 8080)      │       rates.requests / rates.replies   │   (port 8081)      │
│                    │  ────────────────────────────────────▶ │                    │
│                    │            (request-reply)             │                    │
└────────┬───────────┘                                        └────────────────────┘
         │
         ▼
   PostgreSQL
```

### `bank-system` — основной сервис

Чистая многослойная архитектура (5 Gradle-модулей с явной направленностью зависимостей):

```
app            — Spring Boot bootstrap, Security & Kafka config, OpenAPI
presentation   — REST controllers, DTOs, MapStruct presentation-mapper
services       — бизнес-логика, @Transactional, RatesCacheService
dataAccess     — JPA entities, repositories, MapStruct entity-mappers
core           — доменная модель и domain-исключения (без инфраструктурных зависимостей)
```

### `rates-service` — микросервис курсов валют

```
app           — Spring Boot bootstrap, @EnableScheduling
presentation  — REST + global exception handler
service       — RateGeneratorService (publisher), RateRequestListener (replier)
domain        — RateDTO, доменные исключения
```

## Ключевые технические решения

### Spring Security: аутентификация и метод-уровневая авторизация

- `JpaUserDetailsService` загружает пользователя из БД и оборачивает в кастомный `SecurityUser` с `UUID id` (используется в SpEL-выражениях для проверки владельца).
- `SecurityConfig` включает `@EnableMethodSecurity`, HTTP Basic, BCrypt-хэширование паролей.
- Авторизация на уровне методов через `@PreAuthorize` с SpEL-выражениями, проверяющими **роль** и **владельца ресурса** одновременно:

  ```java
  @PreAuthorize("hasRole('ADMIN') or @accountService.getAccountById(#a0).owner.id.toString() == principal.id")
  public List<TransactionResponseDto> getHistory(@PathVariable UUID id, ...) { ... }
  ```

- Роли: `ROLE_ADMIN` (управление пользователями, просмотр всех счетов) и `ROLE_CLIENT` (доступ только к собственным ресурсам). Админ инициализируется через `CommandLineRunner` при первом запуске.
- Swagger UI интегрирован с Basic Auth — авторизация прямо из UI документации.

### Kafka: два паттерна обмена

В `bank-system` реализован гибридный паттерн доступа к курсам валют:

1. **Broadcast (rates.updates)** — `rates-service` каждые 10 секунд публикует все актуальные курсы. `bank-system` слушает топик и обновляет `ConcurrentHashMap`-кэш в памяти. Это горячий путь: при запросе свежий курс отдаётся из кэша без сетевого вызова.
2. **Request-reply (rates.requests / rates.replies)** — если кэш холодный или устаревший (> 15 c), `RatesCacheService` использует `ReplyingKafkaTemplate.sendAndReceive(...)` и синхронно ждёт ответ. На стороне `rates-service` ответ возвращается через `@KafkaListener + @SendTo`.

```java
ProducerRecord<String, String> record = new ProducerRecord<>("rates.requests", currency);
RequestReplyFuture<String, String, RateDTO> future = replyingTemplate.sendAndReceive(record);
ConsumerRecord<String, RateDTO> response = future.get(5, TimeUnit.SECONDS);
```

### Устранение fire-and-forget на стороне продюсера

В исходной реализации `kafkaTemplate.send(...)` вызывался без обработки `CompletableFuture` — сообщение могло потеряться без логирования. Заменено на `whenComplete`-callback с обработкой и успеха (с offset), и ошибок:

```java
kafkaTemplate.send(RATES_TOPIC, currency, rateInfo)
    .whenComplete((result, ex) -> {
        if (ex == null) log.info("Опубликован курс: {} = {} (offset={})", ...);
        else log.error("Не удалось опубликовать курс {}={}: {}", ..., ex);
    });
```

В `application.yml` rates-service настроены продакшен-параметры надёжности продюсера:

```yaml
producer:
  acks: all                      # подтверждение от всех ISR-реплик
  retries: 5
  properties:
    enable.idempotence: true     # exactly-once на стороне продюсера
    max.in.flight.requests.per.connection: 5
    delivery.timeout.ms: 30000
    request.timeout.ms: 10000
```

### Транзакции и финансовая логика

- Все операции изменения счёта обёрнуты `@Transactional` (read-only флаг — для запросов).
- Транзакции переводов учитывают комиссию: `0%` между своими счетами, `3%` другу из списка `friends`, `10%` остальным. Друзья загружаются явно через `findWithFriendsByUserId` — никаких `LazyInitializationException`.
- Конверсия суммы в валюту (USD/EUR) происходит на лету через `RatesCacheService.getRate(currency)` и `BigDecimal` с `RoundingMode.HALF_UP`.

### Оптимизация N+1

- `@EntityGraph(attributePaths = {...})` на репозиториях для жадной загрузки `friends`, `owner`, `transactions` одним запросом.
- Чёткое разделение мапперов: `UserMapper`/`AccountMapper`/`TransactionMapper` для `Entity ⇄ Domain`, `PresentationMapper` для `Domain ⇄ DTO`.

## Функциональность API

- **Users** — регистрация (admin-only), профиль `/me`, друзья (add/remove/list), фильтрация по полу/цвету волос.
- **Accounts** — открытие счёта, deposit/withdraw, transfer с комиссией, история транзакций, баланс в произвольной валюте.
- **Rates** — внутренний микросервис, общающийся с банком только через Kafka.

Все endpoints защищены — авторизация по роли + владельцу ресурса. Описания и схемы ошибок размечены аннотациями OpenAPI (`@Operation`, `@ApiResponses`).

## Запуск

```bash
# 1. Поднять инфраструктуру (PostgreSQL + Kafka в KRaft mode)
cd docker && docker-compose up -d

# 2. Запустить rates-service
./gradlew :rates-service:app:bootRun

# 3. Запустить bank-system
./gradlew :bank-system:app:bootRun
```

API:

- `http://localhost:8080/swagger-ui/index.html` — Swagger UI с Basic Auth
- `http://localhost:8081` — rates-service

Учётка администратора по умолчанию: `admin` / `admin123` (создаётся `CommandLineRunner` при первом запуске).

## Структура проекта

```
.
├── bank-system/
│   ├── app/           # Spring Boot bootstrap, Security, Kafka, OpenAPI
│   ├── core/          # доменная модель
│   ├── dataAccess/    # JPA, репозитории, entity-мапперы
│   ├── services/      # бизнес-логика, RatesCacheService
│   └── presentation/  # REST контроллеры, DTO
├── rates-service/
│   ├── app/           # Spring Boot bootstrap
│   ├── domain/        # RateDTO
│   ├── service/       # generator + request listener
│   └── presentation/  # exception handler
├── docker/
│   └── docker-compose.yml
├── build.gradle
└── settings.gradle
```
