# GlowBook backend

Java 21 / Spring Boot REST backend for the GlowBook salon appointment platform.

## Prerequisites

- JDK 21
- MongoDB (local development defaults to `mongodb://localhost:27017/glowbook`)
- Maven Wrapper included in this project

## Configuration

The default profile is `dev`. The server listens on port `8081` unless `SERVER_PORT` is set. Configure a MongoDB connection string with `MONGODB_URI`; do not commit credentials or production secrets.

Available profiles:

- `dev`: local MongoDB default; may be overridden with `MONGODB_URI`.
- `test`: uses `MONGODB_TEST_URI`, defaulting to `mongodb://localhost:27017/glowbook_test`.
- `prod`: requires `MONGODB_URI`.

Activate a profile with `SPRING_PROFILES_ACTIVE` or `--spring.profiles.active=<profile>`.

Authentication requires `JWT_SECRET`, a Base64-encoded random key of at least 32 bytes. Configure SMTP using Spring's environment-backed properties such as `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, and `SPRING_MAIL_PASSWORD`; the sender address can be set with `GLOWBOOK_MAIL_FROM`. Registration returns `503 EMAIL_DELIVERY_UNAVAILABLE` until SMTP is configured. Do not commit any of these values.

## Run and test

From `glowbook-backend`:

```powershell
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
```

For a containerized local deployment, set `JWT_SECRET` to a Base64-encoded random key of at least 32 bytes and run `docker compose up --build` from this directory. The compose stack includes MongoDB; SMTP values are optional but required for verification and password-reset email delivery. CI runs the Maven test suite on Java 21 with MongoDB.

## API documentation and health

- Liveness: `GET /api/v1/health`
- Actuator health: `/actuator/health` (details are hidden)
- OpenAPI JSON: `/v3/api-docs`
- Swagger UI: `/swagger-ui.html`

OpenAPI and Swagger UI are disabled in the `prod` profile.
Authentication routes include `/api/v1/auth/register`, `/login`, `/verify-contact`, `/resend-verification`, `/forgot-password`, `/reset-password`, `/refresh`, and `/logout`. The public registration endpoint always assigns `CUSTOMER`; email verification is required before login. Reset tokens and refresh sessions are stored as hashes, and password reset revokes refresh sessions. MongoDB-backed fixed-window rate limits are shared across application instances. Protected profile routes are under `/api/v1/users/me`.

Salon discovery is public at `GET /api/v1/salons`; salon reads and service-catalog reads are also public. Salon creation requires `PLATFORM_ADMIN`, and the selected owner must already be an active `SALON_ADMIN` account. Salon and service changes require the owning `SALON_ADMIN` or `PLATFORM_ADMIN`.

Platform administrators can grant or remove `SALON_ADMIN` and `BEAUTICIAN` roles through `/api/v1/admin/users/{userId}/roles`; public registration cannot grant elevated roles. Staff profiles and salon-roster reads are under `/api/v1/salons/{salonId}/staff` and `/api/v1/staff`.

Staff schedules are managed through `/api/v1/staff/{profileId}/schedule` and date-specific overrides. Public availability is queried at `/api/v1/services/{serviceId}/availability?date=YYYY-MM-DD`. Booking creation requires an `Idempotency-Key` header; overlapping intervals are atomically reserved in MongoDB. Customers can list, cancel, and reschedule their bookings. Cancellation is allowed before the scheduled start; appointment transitions are `CONFIRMED` → `IN_PROGRESS` → `COMPLETED`, or `CONFIRMED` → `NO_SHOW` after a 15-minute grace period. Reviews can only be submitted by the customer for a completed appointment.

## Payments, notifications, and additional modules

- Razorpay checkout orders, payment verification, signed webhooks, refund requests, refund status, and invoice summaries are under `/api/v1/bookings/{bookingId}/payments/...`, `/api/v1/payments/razorpay/webhook`, and `/api/v1/bookings/{bookingId}/refunds`. Configure `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, and `RAZORPAY_WEBHOOK_SECRET` (optionally `RAZORPAY_BASE_URL`). Refunds are explicit requests; cancellation does not trigger an automatic refund. Refund reconciliation may require operator review after an ambiguous provider response.
- In-app notifications are listed at `GET /api/v1/notifications/me` and marked read at `PATCH /api/v1/notifications/{notificationId}/read`. Booking-related email is delivered through the persistent retryable outbox when SMTP is configured. Configure Spring Mail properties and `GLOWBOOK_MAIL_FROM`; failed messages retry with a bounded backoff.
- Customers can join, list, and leave the waitlist at `/api/v1/waitlist`. A newly available slot triggers a notification but is not reserved; customers still need to book it.
- Salon appointment analytics are under `/api/v1/salons/{salonId}/analytics`; platform-wide aggregates are under `/api/v1/admin/analytics/overview`. Date ranges use the salon timezone and are access-controlled.
- Optional beauty advice is available at `POST /api/v1/ai/beauty-advice`. Configure `GLOWBOOK_AI_ENDPOINT`, `GLOWBOOK_AI_API_KEY`, and `GLOWBOOK_AI_MODEL`. Without a provider key/model, this endpoint returns `503 AI_PROVIDER_UNAVAILABLE`. When configured, the request text is sent to that provider; the response is general beauty information, not medical advice.
- Salon reviews can be listed at `/api/v1/salons/{salonId}/reviews`, submitted at `/api/v1/bookings/{bookingId}/reviews`, and moderated at `/api/v1/reviews/{bookingId}/visibility`.

The project includes a Java 21 CI workflow and Docker/Compose deployment files. The Maven test suite exercises the application and integrations with fakes/mocks; live Razorpay, SMTP, and AI-provider calls have not been run here. Docker/Compose execution has not been verified in this environment. Configure real secrets through the deployment platform, validate provider sandbox/webhook flows, and review operational/security requirements before production use.

Every response includes an `X-Request-ID` header. API errors include the same ID for troubleshooting.

## Architecture

The backend is a modular monolith under `com.glowbook`. HTTP controllers expose DTOs, services own business rules, and repositories own persistence. Shared HTTP response, exception, and web concerns live in `common`.
