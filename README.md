# MeshPay
 
Offline UPI-style payments over a **simulated mesh network**, built with Spring Boot.
 
> 🚧 **Work in progress.** The database and persistence layers are in place, and the settlement service is being built. The mesh flow is not implemented yet.
>
> This is a learning project. It does not connect to real UPI or move real money.
 
## The idea
 
A sender without internet creates a payment packet. The packet hops across nearby devices until it reaches one with internet (a bridge), which uploads it to the server for settlement. The server has to make sure each payment is settled safely and only once.
 
## Distributed systems concepts (planned)
 
The mesh will be simulated, so this is not a production distributed system. It is meant to explore these problems:
 
- **Duplicate delivery:** the same packet may arrive through several bridges.
- **Idempotency:** a payment must be settled only once, however many times it arrives.
- **Gossip-style propagation:** packets spread from device to device.
- **Delayed delivery:** a payment may reach the server long after it was created.
- **Concurrency:** simultaneous settlements must not corrupt balances.
 
## Current status
 
| Area | Status |
|---|---|
| Database schema with Flyway migrations | ✅ Done |
| JPA entities and repositories | ✅ Done |
| Database constraints | ✅ Done (some tests pending) |
| Atomic money transfer (`SettlementService`) | 🔨 In progress |
| Integration tests | ⏳ Pending |
| Mesh simulation and bridge upload | 📋 Planned |
 
## Tech stack
 
- Java 21
- Spring Boot 4.0.10
- Spring Data JPA (Hibernate) with HikariCP
- MySQL
- Flyway
- Maven
 
## Data model
 
- **accounts:** UPI ID, holder name, balance (stored in paise), status, version
- **transactions:** packet hash, sender, receiver, nonce, status, bridge ID, signed time
 
## Getting started
 
**Prerequisites:** JDK 21 and a running MySQL server.
 
1. Create the database:
 
   ```sql
   CREATE DATABASE upimesh;
   ```
 
2. Set your credentials in `src/main/resources/application.properties`:
 
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/upimesh
   spring.datasource.username=YOUR_USERNAME
   spring.datasource.password=YOUR_PASSWORD
   spring.flyway.enabled=true
   spring.jpa.hibernate.ddl-auto=validate
   ```
 
3. Run the application:
 
   ```bash
   ./mvnw spring-boot:run
   ```
 
   On Windows, use `mvnw.cmd spring-boot:run`. Flyway creates the tables on startup.



 
