# JAVA-P033 – EV Charging Slot Reservation Hub

Console-based Java and MySQL application for managing EV charging stations, chargers, booking slots, electric vehicle profiles, conflict-free slot reservations, cost estimation, and Stream API reports.

## Key Concepts Covered (25CSE0202 Syllabus)
- **OOP**: Encapsulation, enums (`ConnectorType`, `ReservationStatus`), repository abstraction (`ReservationRepository`)
- **Collections**: `HashMap` for O(1) station/charger/vehicle/reservation lookups and `ArrayList` for slots and chronological schedules
- **Exception Handling**: Checked (`ReservationException`) and unchecked (`InvalidInputException`, `RepositoryException`) custom exceptions
- **Multithreading & Synchronization**: `synchronized` service methods, `AtomicInteger` ID generators, and `ExecutorService` concurrency demo
- **JDBC & MySQL**: `DatabaseManager` with `db.properties`, `PreparedStatement`, `ON DUPLICATE KEY UPDATE`, and atomic multi-table transactions
- **Stream API**: Station-wise reservations, charger utilization %, and estimated revenue reports + CSV import/export

## Quick Start
1. Run `sql/schema.sql` in MySQL Workbench to create `ev_charging_hub`.
2. Copy `db.properties.example` to `db.properties` and set your MySQL password.
3. Compile and run `Main.java`, `PrototypeDemo.java`, or `HubTest.java` (with `mysql-connector-j` on classpath).
