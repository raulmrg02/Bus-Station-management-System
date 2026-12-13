# Bus Station Management System (Thema 1)

## Docker

Start the MySQL container defined in `docker-compose.yml` with:

```shell
docker compose up -d
```

## Storage configuration

Start the application with `./mvnw spring-boot:run` and open `http://localhost:8080/home` to choose file, in-memory,
or MySQL storage. The choice is shared by all users of the running application and can be changed from the Home /
Data source link on every page. Switching sources selects that source's existing data; it does not copy data between
them. File storage persists JSON files under `src/main/resources/data`; in-memory storage starts with ten sample
records per model and is cleared when the application stops. MySQL uses the connection configured in
`application-mysql.properties`; start its container with `docker compose up -d` before selecting it.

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