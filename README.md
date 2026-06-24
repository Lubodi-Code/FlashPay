# ⚡ FlashPay

> Instant **SINPE-style** transfers, built with the architecture of a real banking system.

A **functional payment-processor sandbox** — the same idea as an exchange _testnet_.
The code, the database and the logic are real (idempotency, double-entry accounting,
concurrency control); the only fictional part are the accounts and the balances. It does not
connect to the real SINPE network nor move actual money.

**Stack:** Java 21 · Spring Boot 3 (hexagonal/DDD) · Vue 3 + Vite · PostgreSQL · Flyway · Docker

---

## The problem it solves

Costa Rican banking is modernizing its legacy _cores_ toward decoupled, event-driven
architectures. FlashPay demonstrates the fundamentals of that work:

- **Core modernization** — hexagonal architecture (domain isolated from infrastructure), ready
  to evolve without a full rewrite.
- **Payments / SINPE** — the flow of an interbank transfer: funds validation, accounting entries
  and immediate confirmation.
- **Resilience** — correct handling of retries and concurrency, the two points where a money
  system tends to fail.

---

## Architecture

```
 Vue 3 frontend              Spring Boot (hexagonal)                 PostgreSQL
 accounts · transfer    ─►   REST API  (validates Idempotency-Key)
 history                       │
                               ▼
                          TransferService  ──►  TransferExecutor   ──►  accounts (balances + @Version)
                          (concurrency retry)   (single @Transactional)  ledger   (entries)
                               │                                         transfers(idempotency_key)
                               │                                         outbox   (events)
                               ▼
                          OutboxPoller  ──►  EventPublisher  ──►  (RabbitMQ / Kafka in production)
```

### Lifecycle of a transfer

1. The Vue frontend sends the transfer with a unique **`Idempotency-Key`**.
2. The API checks the key: if it already exists, it returns the stored result **without moving money again**.
3. The `TransferExecutor` loads the accounts, validates funds and builds the **debit + credit**.
4. In a **single transaction** it persists balances, entries and the event in `outbox`.
5. A _poller_ publishes the events: this is where a real broker (RabbitMQ / Kafka) plugs in.

### Layers (hexagonal)

```
backend/src/main/java/com/flashpay
├── domain/          # pure model + ports (no Spring, no JPA)
│   ├── model/       # Account, Money, LedgerEntry, Transfer, OutboxEvent
│   ├── port/        # AccountRepository, LedgerRepository, OutboxRepository, ...
│   └── exception/
├── application/     # use cases: TransferService (retry) + TransferExecutor (@Transactional)
└── infrastructure/  # adapters: JPA, REST, outbox poller (the "outside world")
```

The domain knows nothing about Spring or Postgres. Infrastructure implements the ports. Switching
database or web framework never touches the business logic.

---

## Concepts it demonstrates

| Concept | What it does | Where to look |
|---|---|---|
| **Double entry** | Every transfer generates two entries: a debit on the source, a credit on the destination. The balance is **derived**, never edited by hand. | [`TransferExecutor`](backend/src/main/java/com/flashpay/application/TransferExecutor.java) |
| **Idempotency** | One key per request guarantees that a double-click or a timeout retry moves money **exactly once**. Backed by a `UNIQUE` constraint in the database. | `idempotency_key` + [`V1__init.sql`](backend/src/main/resources/db/migration/V1__init.sql) |
| **Optimistic locking** | `@Version` on the account: two concurrent transfers do not corrupt the balance; one retries. | [`TransferService`](backend/src/main/java/com/flashpay/application/TransferService.java) |
| **Outbox pattern** | The `TransferCompleted` event is written in the **same transaction** as the money; a poller publishes it afterwards. | [`OutboxPoller`](backend/src/main/java/com/flashpay/infrastructure/outbox/OutboxPoller.java) |

---

## How to run it

### Option A — Docker Compose (all at once)

```bash
docker compose up --build
```

- Frontend → http://localhost:8081
- API → http://localhost:8080
- Postgres → localhost:5432 (`flashpay` / `flashpay`)

### Option B — local for development

```bash
# 1. database
docker compose up -d db

# 2. backend
cd backend && ./mvnw spring-boot:run        # or: mvn spring-boot:run

# 3. frontend
cd frontend && npm install && npm run dev   # http://localhost:5173
```

Flyway creates the schema and seeds 4 demo accounts (Ana, Bruno, Carla, Diego) on startup.

---

## API

| Method | Path | Description |
|---|---|---|
| `GET`  | `/api/accounts` | List of accounts with balance |
| `GET`  | `/api/accounts/{id}/ledger` | Accounting entries for an account |
| `POST` | `/api/transfers` | Create a transfer (header `Idempotency-Key`) |
| `GET`  | `/api/transfers?limit=25` | Recent history |

Example — **test idempotency** by running this twice with the same key:

```bash
curl -i -X POST http://localhost:8080/api/transfers \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: demo-001" \
  -d '{
        "sourceAccountId": "11111111-1111-1111-1111-111111111111",
        "destinationAccountId": "22222222-2222-2222-2222-222222222222",
        "amount": 1500.00
      }'
```

The first time it responds `201 Created`; the second, `200 OK` with `"replayed": true` and **without**
moving money again.

---

## Tests

```bash
cd backend && mvn test
```

[`TransferServiceTest`](backend/src/test/java/com/flashpay/application/TransferServiceTest.java) covers
the four key properties with in-memory ports (no DB): balanced double entry, idempotency,
insufficient funds and writing the event to the outbox.

---

## Deployment (zero cost)

- **Database** → [Neon](https://neon.tech) (serverless Postgres).
- **Backend** → [Render](https://render.com) or Koyeb (Docker container). See [`render.yaml`](render.yaml).
- **Frontend** → Cloudflare Pages (`npm run build`, build dir `dist`, var `VITE_API_URL`).

Result: a live link for your CV and LinkedIn, with no hosting cost.

---

### One-liner for CV / LinkedIn

> Instant transfer service with **double-entry ledger, idempotency and event-driven (outbox)
> architecture** — the core of a payments processor, deployed live.

---

**Luis Felipe Bolaños Dixon** · [github.com/Lubodi-Code](https://github.com/Lubodi-Code)
