# ⚡ FlashPay

> Transferencias instantáneas estilo **SINPE**, con la arquitectura de un sistema bancario real.

Un **sandbox funcional de un procesador de pagos** — la misma idea que el _testnet_ de un exchange.
El código, la base de datos y la lógica son reales (idempotencia, contabilidad de doble entrada,
control de concurrencia); lo único ficticio son las cuentas y el saldo. No se conecta a la red SINPE
real ni mueve colones de verdad.

**Stack:** Java 21 · Spring Boot 3 (hexagonal/DDD) · Vue 3 + Vite · PostgreSQL · Flyway · Docker

---

## El problema que resuelve

La banca costarricense está modernizando sus _cores_ heredados hacia arquitecturas desacopladas y
event-driven. FlashPay demuestra los fundamentos de ese trabajo:

- **Modernización de core** — arquitectura hexagonal (dominio aislado de la infraestructura), lista
  para evolucionar sin reescribir todo.
- **Pagos / SINPE** — el flujo de una transferencia interbancaria: validación de fondos, asientos
  contables y confirmación inmediata.
- **Resiliencia** — manejo correcto de reintentos y concurrencia, los dos puntos donde un sistema de
  dinero suele fallar.

---

## Arquitectura

```
 Vue 3 frontend              Spring Boot (hexagonal)                 PostgreSQL
 cuentas · transferir   ─►   API REST  (valida Idempotency-Key)
 historial                     │
                               ▼
                          TransferService  ──►  TransferExecutor   ──►  accounts (saldos + @Version)
                          (retry concurrencia)  (1 sola @Transactional)  ledger   (asientos)
                               │                                         transfers(idempotency_key)
                               │                                         outbox   (eventos)
                               ▼
                          OutboxPoller  ──►  EventPublisher  ──►  (RabbitMQ / Kafka en producción)
```

### Flujo de una transferencia

1. El frontend Vue envía la transferencia con un **`Idempotency-Key`** único.
2. La API revisa la llave: si ya existe, devuelve el resultado guardado **sin mover plata de nuevo**.
3. El `TransferExecutor` carga las cuentas, valida fondos y arma **débito + crédito**.
4. En **una sola transacción** se guardan saldos, asientos y el evento en `outbox`.
5. Un _poller_ publica los eventos: aquí se enchufa un broker real (RabbitMQ / Kafka).

### Capas (hexagonal)

```
backend/src/main/java/com/flashpay
├── domain/          # modelo puro + puertos (sin Spring ni JPA)
│   ├── model/       # Account, Money, LedgerEntry, Transfer, OutboxEvent
│   ├── port/        # AccountRepository, LedgerRepository, OutboxRepository, ...
│   └── exception/
├── application/     # casos de uso: TransferService (retry) + TransferExecutor (@Transactional)
└── infrastructure/  # adaptadores: JPA, REST, outbox poller (el "mundo exterior")
```

El dominio no conoce a Spring ni a Postgres. La infraestructura implementa los puertos. Cambiar de
base de datos o de framework web no toca la lógica de negocio.

---

## Conceptos que demuestra

| Concepto | Qué hace | Dónde mirar |
|---|---|---|
| **Doble entrada** | Cada transferencia genera dos asientos: débito en origen, crédito en destino. El saldo se **deriva**, nunca se edita a mano. | [`TransferExecutor`](backend/src/main/java/com/flashpay/application/TransferExecutor.java) |
| **Idempotencia** | Una llave por petición garantiza que un doble-click o un reintento por timeout mueva el dinero **una sola vez**. Respaldada por un `UNIQUE` en la base. | `idempotency_key` + [`V1__init.sql`](backend/src/main/resources/db/migration/V1__init.sql) |
| **Bloqueo optimista** | `@Version` en la cuenta: dos transferencias concurrentes no corrompen el saldo; una reintenta. | [`TransferService`](backend/src/main/java/com/flashpay/application/TransferService.java) |
| **Patrón Outbox** | El evento `TransferCompleted` se escribe en la **misma transacción** que el dinero; un poller lo publica luego. | [`OutboxPoller`](backend/src/main/java/com/flashpay/infrastructure/outbox/OutboxPoller.java) |

---

## Cómo correrlo

### Opción A — Docker Compose (todo de una)

```bash
docker compose up --build
```

- Frontend → http://localhost:8081
- API → http://localhost:8080
- Postgres → localhost:5432 (`flashpay` / `flashpay`)

### Opción B — local para desarrollo

```bash
# 1. base de datos
docker compose up -d db

# 2. backend
cd backend && ./mvnw spring-boot:run        # o: mvn spring-boot:run

# 3. frontend
cd frontend && npm install && npm run dev   # http://localhost:5173
```

Flyway crea el esquema y siembra 4 cuentas de demo (Ana, Bruno, Carla, Diego) al arrancar.

---

## API

| Método | Ruta | Descripción |
|---|---|---|
| `GET`  | `/api/accounts` | Lista de cuentas con saldo |
| `GET`  | `/api/accounts/{id}/ledger` | Asientos contables de una cuenta |
| `POST` | `/api/transfers` | Crea una transferencia (header `Idempotency-Key`) |
| `GET`  | `/api/transfers?limit=25` | Historial reciente |

Ejemplo — **probá la idempotencia** corriendo esto dos veces con la misma llave:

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

La primera vez responde `201 Created`; la segunda, `200 OK` con `"replayed": true` y **sin** mover
plata otra vez.

---

## Tests

```bash
cd backend && mvn test
```

[`TransferServiceTest`](backend/src/test/java/com/flashpay/application/TransferServiceTest.java) cubre
las cuatro propiedades clave con puertos en memoria (sin DB): doble entrada balanceada, idempotencia,
fondos insuficientes y la escritura del evento en outbox.

---

## Despliegue (costo cero)

- **Base de datos** → [Neon](https://neon.tech) (Postgres serverless).
- **Backend** → [Render](https://render.com) o Koyeb (contenedor Docker). Ver [`render.yaml`](render.yaml).
- **Frontend** → Cloudflare Pages (`npm run build`, build dir `dist`, var `VITE_API_URL`).

Resultado: un link en vivo para CV y LinkedIn, sin costo de hosting.

---

### Línea para CV / LinkedIn

> Servicio de transferencias instantáneas con **ledger de doble entrada, idempotencia y arquitectura
> event-driven (patrón outbox)** — los fundamentos de un núcleo de pagos, desplegado en la nube.

> _Instant transfer service with double-entry ledger, idempotency and event-driven (outbox)
> architecture — the core of a payments processor, deployed live._

---

**Luis Felipe Bolaños Dixon** · [github.com/Lubodi-Code](https://github.com/Lubodi-Code)
