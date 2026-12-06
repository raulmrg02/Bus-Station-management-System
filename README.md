# Bus Station Management System (Thema 1)

## Docker

Start the MySQL container defined in `docker-compose.yml` with:

```shell
docker compose up -d
```

## Storage configuration

Choose exactly one storage profile. The default `file` profile persists data in JSON files. The `memory` profile stores
data in memory and starts with ten sample records for each model; all memory data is lost when the application stops.
Do not activate both profiles together. File storage uses the `src/main/resources/data` directory relative to the
application's working directory, and file-mode changes are written there.

To start with the ten in-memory sample records:

```shell
./mvnw spring-boot:run -Dspring-boot.run.profiles=memory
```

To use persistent file storage, run `./mvnw spring-boot:run` or explicitly select `file` with
`-Dspring-boot.run.profiles=file`.

The `mysql` profile connects to the MySQL database configured in `application-mysql.properties`. On its first
startup, it creates ten example records for each entity and links the related stations, routes, trips, staff,
passengers, duty assignments, and tickets. A database-side initialization marker prevents the examples from being
recreated on later startups, so edits and deletions remain in effect.

Start the application with the MySQL profile using:

```shell
./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql
./mvnw spring-boot:run "-Dspring-boot.run.profiles=mysql"``

## Architecture Decisions

### 1. Granular Controller & Domain Service Design

* **Decision:** We use focused controllers for the main entities and eight domain services. Services are organized by
  business responsibility rather than enforcing a separate service for every entity; related workflows are coordinated
  together (for example, ticket booking with passengers and trips, and trip scheduling with duty assignments).
* **Reason:** This keeps HTTP routing separate from business logic while avoiding artificial service boundaries. Each
  service remains focused on a cohesive domain responsibility and its validations, keeping the code modular and
  maintainable.

### 2. In-Memory Data Storage (`ConcurrentHashMap`)

* **Decision:** We backed our in-memory repositories with `ConcurrentHashMap<ID, T>` rather than a standard `ArrayList`.
* **Reason:**
    * **Thread Safety:** Spring Boot handles requests concurrently across multiple worker threads. `ConcurrentHashMap`
      avoids race conditions and `ConcurrentModificationException` during concurrent reads and writes.
    * **Performance:** Direct ID lookups (`findById`) and deletions run in $\mathcal{O} (1)$ constant time instead
      of $\mathcal{O} (n)$ linear scans.

### 3. Generic In-Memory Repository (`InMemoryRepository<T, ID>`)

* **Decision:** We created a shared generic base class and a `CrudRepository<T, ID>` interface, passing an `idExtractor`
  function (e.g., `BusStation::getId`).
* **Reason:** This eliminates repetitive CRUD boilerplate (**DRY** principle). Services depend on typed
  `CrudRepository<T, ID>` interfaces instead of concrete repository classes, so an alternative data source can be
  introduced without changing service signatures (**Dependency Inversion Principle**).

---

## OOP & UML Adjustments

### 1. Hoisting `assignments` to `Staff`

* **Decision:** We moved the `assignments` list up to the abstract `Staff` base class instead of duplicating it in
  `Driver` and `TripManager`.
* **Reason:** Eliminates redundant fields and accessors (**DRY**), while enabling generic staff duty operations without
  downcasting (**Liskov Substitution Principle** and polymorphism).

### 2. Strongly Typed Enums over Magic Strings

* **Decision:** We replaced plain strings with explicit enums (`BusStatus`, `TripStatus`, `DutyRole`).
* **Reason:** Prevents invalid domain states (e.g., typos in trip status) and provides automatic validation at compile
  and HTTP request levels.

### 3. `LocalDateTime` over `String`

* **Decision:** Attributes like `startTime` and `arrivalTime` use `java.time.LocalDateTime`.
* **Reason:** Fulfills the project requirement forbidding strings for temporal data and allows proper date/time
  validation and sorting.

---

## Model Extensions (Requirement 5)

We added new properties to 3 model classes:

1. **`Bus`**: Added `modelName` (`String`) and `manufactureYear` (`int`) for fleet tracking.
2. **`Passenger`**: Added `email` (`String`) for contact and ticketing notifications.
3. **`BusTrip`**: Added `arrivalTime` (`LocalDateTime`) to support trip duration tracking.
   Health check endpoint: `GET http://localhost:8080/hello` $\rightarrow$ returns `"Die Anwendung funktioniert!"`