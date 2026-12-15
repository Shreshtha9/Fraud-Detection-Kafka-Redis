# Fraud Detection — Event-Driven Banking Microservices (Kafka · Redis · SAGA)

A banking-transfer backend built as six Spring Boot microservices. Every transfer is screened for fraud in real time; suspicious transfers are held for OTP verification, and failed or abandoned ones are rolled back with a compensating refund (SAGA pattern).

**Stack:** Java 21 · Spring Boot 4 · Spring Cloud Gateway · Spring Kafka · Redis · MySQL · OpenFeign · Razorpay · Docker Compose

## Architecture

| Service | Port | Responsibility |
|---|---|---|
| api-gateway | 8080 | Single entry point; Redis-backed rate limiting per client IP |
| account-service | 8081 | Accounts, balances, debit/credit, blocks accounts on fraud events |
| transaction-service | 8082 | Transfer SAGA, OTP verification, refunds |
| payment-service | 8083 | Razorpay order creation + webhook handling |
| fraud-detection-service | 8084 | Rule-based fraud checks on every initiated transfer |
| notification-service | 8085 | Consumes events and emits alerts (logged; no real email/SMS yet) |

Infrastructure (Docker Compose): Kafka + Zookeeper, Redis, MySQL.

## Transfer flow (SAGA, event-driven)

1. `POST /api/v1/transactions/transfer` → transaction-service debits the sender via Feign and saves the transfer as `PROCESSING`, then publishes `transaction.initiated`.
2. fraud-detection-service consumes it and runs three checks:
   - **Velocity:** more than 5 transactions per 60 s per account (Redis counter with TTL)
   - **Unusual amount:** amount above 5x the account's running average (Redis)
   - **Balance:** amount above 90% of the sender's balance (live balance via Feign)
3. **Clean** → `fraud.check.clean` → transfer is `COMPLETED` → `transaction.completed` → account-service credits the receiver, notification-service sends debit/credit alerts.
4. **Suspicious** → `verification.required` → a 6-digit OTP (SecureRandom) is stored in Redis with a 5-minute TTL, status becomes `PENDING_VERIFICATION`, and `transaction.otp.generated` triggers a notification.
5. `POST /api/v1/transactions/{id}/verify?otp=...`
   - correct OTP → transfer completes
   - expired OTP → compensating refund
   - wrong OTP → `fraud.detected` (account is blocked) + compensating refund

Consumers check the transaction status (`PROCESSING`) before acting, so a redelivered Kafka message is skipped rather than processed twice.

### Kafka topics
`transaction.initiated` · `fraud.check.clean` · `verification.required` · `transaction.otp.generated` · `transaction.completed` · `transaction.refunded` · `fraud.detected` · `payment.completed` · `payment.failed`

## Run locally

```bash
docker compose up -d        # Kafka, Zookeeper, Redis, MySQL
# set DB_PASSWORD (and Razorpay keys for payment-service) as environment variables
# then start each service (needs Java 21), e.g.:
cd account-service/account-service && ./mvnw spring-boot:run
```
Start order: account → transaction → fraud-detection → notification → payment → api-gateway.
DB credentials and Razorpay keys are read from environment variables (`DB_USERNAME`, `DB_PASSWORD`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`); see `.env.example`.

## Known limitations / roadmap
- Notification service logs alerts instead of sending email/SMS
- Razorpay webhook signature is not verified yet
- No automated tests yet (only context-load stubs)
- Application services are not containerised yet (only infrastructure is)