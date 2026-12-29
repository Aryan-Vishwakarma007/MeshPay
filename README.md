<div align="center">
 
# 📡 MeshPay
 
**Offline UPI-style payments relayed over a simulated mesh network**
 
![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.0.10-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Hibernate](https://img.shields.io/badge/Hibernate-JPA-59666C?style=for-the-badge&logo=hibernate&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-Migrations-CC0200?style=for-the-badge&logo=flyway&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-Build-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
 
</div>
 
<!-- Screenshot: save it as docs/dashboard.png, then remove these comment markers
![MeshPay dashboard](docs/dashboard.png)
-->
 
## Overview
 
A sender without internet creates an encrypted payment packet. The packet hops between nearby phones until it reaches a **bridge** device with connectivity, which uploads it to the server for settlement.
 
> MeshPay is a simulation. It does not connect to real UPI, use Bluetooth or move real money.
 
## Features
 
- **Hybrid encryption:** AES-256-GCM for the payload, RSA-2048 OAEP for the AES key
- **Gossip propagation** across five virtual phones with a TTL hop limit
- **Duplicate protection:** atomic in-memory claim on the SHA-256 packet hash, backed by database unique constraints
- **Safe settlement:** a single database transaction with pessimistic row locks taken in a fixed order to avoid deadlocks
- **Replay protection:** packets older than 24 hours or dated over 5 minutes ahead are rejected
- **Versioned schema** with Flyway and a built-in web dashboard
 
## Architecture
 
```mermaid
flowchart LR
    A[Sender phone] -->|encrypted packet| B[Stranger phones]
    B --> C[Bridge 1]
    B --> D[Bridge 2]
    C -->|upload| E[Ingestion]
    D -->|upload| E
    E --> F[Settlement]
    F --> G[(MySQL)]
```
 
### Ingestion pipeline
 
```mermaid
flowchart LR
    H[Hash] --> I{Seen before?}
    I -->|yes| X[Drop duplicate]
    I -->|no| J[Decrypt] --> K[Freshness check] --> L[Lock and settle]
```
 
## Project structure
 
```text
src/main/java/com/upi/mesh
├── config        Clock bean
├── controller    REST endpoints
├── crypto        Encryption and hashing
├── exception     Custom exceptions
├── model         Entities, records and enums
├── repository    Spring Data JPA repositories
└── service       Mesh, idempotency, ingestion and settlement
src/main/resources
├── db/migration  Flyway scripts
└── static        Dashboard
```
 
## Getting started
 
**Prerequisites:** JDK 21 and a running MySQL server.
 
```bash
git clone https://github.com/Aryan-Vishwakarma007/MeshPay.git
cd MeshPay
```
 
```sql
CREATE DATABASE upimesh;
```
 
Create `secret.properties` in the project root (it is git-ignored):
 
```properties
spring.datasource.password=YOUR_PASSWORD
```
 
The default username is `root`; change it in `application.properties` if needed. Then run:
 
```bash
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```
 
Open **http://localhost:8080**. Flyway creates the tables and seeds Alice, Bob and Charlie.
 
## Demo flow
 
1. **Send payment** to place an encrypted packet on Alice's phone.
2. **Spread to phones** to gossip it across the mesh.
3. **Upload from bridges**: one upload settles and the other is dropped as a duplicate.
 
## API reference
 
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/demo/send` | Create and inject a payment packet |
| POST | `/api/mesh/gossip` | Run one gossip round |
| GET | `/api/mesh/state` | Packets held by each device |
| POST | `/api/mesh/flush` | Upload packets from all bridges |
| POST | `/api/mesh/reset` | Clear the mesh and duplicate cache |
| POST | `/api/bridge/ingest` | Ingest a single packet |
| GET | `/api/accounts` | List accounts and balances |
| GET | `/api/transactions` | Last 20 transactions |
 
Sample request for `/api/demo/send` (amounts are in paise):
 
```json
{ "senderUpiId": "alice@mesh", "receiverUpiId": "bob@mesh", "amountPaise": 10000 }
```
 
## Data model
 
```mermaid
erDiagram
    ACCOUNTS ||--o{ TRANSACTIONS : sends
    ACCOUNTS ||--o{ TRANSACTIONS : receives
    ACCOUNTS {
        bigint id PK
        varchar upi_id UK
        bigint balance_paise
        enum status
    }
    TRANSACTIONS {
        bigint id PK
        char packet_hash UK
        bigint sender_account_id FK
        bigint receiver_account_id FK
        bigint amount_paise
        varchar nonce
        enum status
    }
```
 
## Tests
 
Create a `upimesh_test` database, then run `./mvnw test`.
 
## Limitations and roadmap
 
- [ ] Sender authentication with digital signatures (senders are currently unverified)
- [ ] Persistent server keys (a new key pair is generated on each restart)
- [ ] Shared duplicate cache such as Redis (currently in memory)
- [ ] Concurrency tests for the ingestion flow
- [ ] Real device-to-device transport
 
