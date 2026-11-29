# Molinex Platform Backend

Java 27, Spring Boot 4.1.2, MySQL, Spring Data JPA and OpenAPI.

## Bounded contexts

| Context | Package | Main responsibility |
| --- | --- | --- |
| Production Management | `production` | Receptions, batches and production records |
| Quality and Yield Control | `quality` | Quality assessments, yield and waste |
| Asset and Maintenance Management | `assets` | Machines and maintenance |
| Operational Intelligence | `intelligence` | Readings, anomaly detection, alerts and recommendations |
| Commercial Engagement | `commercial` | Commercial inquiries, plan catalog, subscriptions and sandbox payments |
| Reporting and Analytics | `reporting` | Operational summary, production/maintenance reports and trends |
| Identity and Access Management | `iam` | Customer onboarding, mills, memberships, profiles, credentials and tokens |

Each module separates `domain`, `application`, `infrastructure` and `interfaces`.
The domain has no JPA entities. Persistence entities, assemblers and repository adapters remain in infrastructure.
Cross-context references use scalar identifiers and published contracts; there are no new foreign keys between bounded contexts.
Reporting owns read projections and does not define Aggregate Roots for queries.

## Run locally

Use a running MySQL instance. Configure the **MolinexPlatformApplication** run configuration in IntelliJ,
rather than an `All in package` test configuration.

| Environment variable | Local value |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` |
| `DATABASE_URL` | `localhost` (host only, not a JDBC URL) |
| `DATABASE_PORT` | Your MySQL port, usually `3306` |
| `DATABASE_NAME` | `molinex-platform` for a fresh local database |
| `DATABASE_USER` | Your local MySQL user |
| `DATABASE_PASSWORD` | Your local MySQL password |
| `JWT_SECRET` | Your private signing key, at least 32 UTF-8 bytes |
| `PORT` | `8080` |

IntelliJ can inherit Windows variables. Values configured explicitly for this run override inherited values.
The `dev` profile uses Hibernate schema updates; an existing schema with the same host and name shares data.
This revision changes the ownership schema. Use an empty local database for the first execution;
see the existing-database upgrade notes below before reusing a populated schema.

Run `MolinexPlatformApplication`, or from a terminal with those variables configured:

```powershell
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.arguments=--spring.profiles.active=dev'
```

Swagger: http://localhost:8080/swagger-ui/index.html

OpenAPI: http://localhost:8080/v3/api-docs

## Deployment

Swagger: https://molinex-platform-backend-vanguard.azurewebsites.net/swagger-ui/index.html

For a complete containerized local environment, copy `.env.example` to `.env`, replace the local
password and JWT placeholders, and run:

```powershell
docker compose -f docker-compose.container-db.yml up -d --build
```

The Compose project is named `molinex-platform`, the API is exposed on `8080`, and MySQL is exposed
on `3309` by default to avoid colliding with an installed MySQL server. Override `PORT` or
`MYSQL_HOST_PORT` in `.env` when those host ports are already in use. The containerized database is
named `molinex-platform` and remains isolated in its Docker volume.

No passwords, Windows environment dumps or IDE settings are included in this package.

## Internationalization

The resources contain:

- `messages.properties` and `messages_es.properties` for application errors and domain validation keys.
- `ValidationMessages.properties` and `ValidationMessages_es.properties` for Jakarta constraints.
- A request locale resolver and validator configuration for English and Spanish.

Send `Accept-Language: es` or `Accept-Language: en`.
In Swagger, expand an operation, click **Try it out**, type `en` or `es` in the **Accept-Language** header field, then execute the request. Each controller operation declares this optional request header, following the Java guide. This changes API error and validation messages; Swagger UI labels remain in their own language.
Unsupported languages default to English, independently of the operating system language.
JSON property names and enum values remain stable. Swagger descriptions are documentation, not translated UI text.

`ApplicationError(code, message, details)` follows the guide's error contract. The ProblemDetail assembler
looks up a key derived from the error code, then the error family, and finally uses the fallback message.
For example, `MACHINE_NOT_FOUND` resolves to `error.machine-not-found.message`.
The localized general text is returned in `detail`. A domain guard emits a stable key such as
`validation.maintenance-record.machine-id.required`; the REST assembler resolves that key from the same
message catalog and returns the translated reason in `details`. Other diagnostic context is preserved.
Aggregates, value objects, commands and queries do not look up bundles or depend on the request locale.
Problem titles use the guide's standard English labels. Configured business text, such as an operational
recommendation, is returned as configured rather than treated as a translation key.

Jakarta constraints use placeholders such as `@NotNull(message = "{validation.not-null}")` and resolve them
through `ValidationMessages`. Domain exceptions carry the key without braces; their translation happens
at the REST boundary, whether the error arrives through `ApplicationError` or `GlobalExceptionHandler`.
Keys describe the model and invariant; they are not generated from English sentences at runtime.

For example, authorize Swagger with a valid token and execute
`GET /api/v1/operational-readings?machineId=0` with `Accept-Language: es`.
The response is 400, with `detail` equal to `Validación fallida` and `details` equal to
`El identificador de la máquina debe ser positivo`. Repeat with `en` to see the English reason.

## Operational Intelligence

Aligned with US-22 through US-26 and TS-04, and the detailed Event Storming:

1. `RegisterOperationalReadingCommand` records a reading and raises `OperationalReadingRecorded`.
2. An after-commit policy issues `DetectOperationalAnomalyCommand`.
3. The domain service creates an anomaly only when the applicable criterion is violated.
4. An after-commit policy issues `GenerateOperationalAlertCommand` only when attention is required.
5. Queries expose readings, anomaly history, alerts and maintenance recommendations.

| Method | Route |
| --- | --- |
| POST / GET | `/api/v1/operational-readings` |
| GET | `/api/v1/operational-readings/{id}` |
| GET | `/api/v1/operational-anomalies` |
| GET | `/api/v1/operational-anomalies/{id}` |
| PUT | `/api/v1/operational-anomalies/{id}/acknowledgement` |
| PUT | `/api/v1/operational-anomalies/{id}/resolution` |
| GET | `/api/v1/alerts` |
| GET | `/api/v1/alerts/{id}` |
| PUT | `/api/v1/alerts/{id}/acknowledgement` |
| PUT | `/api/v1/alerts/{id}/closure` |
| GET | `/api/v1/maintenance-recommendations` |

List queries support `machineId`; anomalies and alerts also support `status`.
The referenced machine must exist. Its identity is checked through the Assets facade and a consumer ACL.

A sensor gateway or an authorized client can submit this request after a machine exists:

```json
{
  "machineId": 1,
  "variableName": "temperature",
  "value": 85.5,
  "unitSymbol": "C",
  "recordedAt": "2026-11-27T10:00:00Z"
}
```

### Evaluation criteria

The report leaves real thresholds and their responsibility open. No universal machine limits are assumed.
Copy **approved** rules into an active Spring profile using the structure in
`src/main/resources/intelligence-rules.example.properties`.
That file is an example and is not loaded automatically.

A rule can target one machine; a machine-specific rule takes precedence over a general rule for the same variable.
Units must match. Bounds are inclusive.
A reading without a configured criterion is stored without inventing an anomaly.

The anomaly retains its criterion, priority and recommendation so subsequent configuration changes do not rewrite history.
Each reading can produce at most one anomaly; each anomaly can produce at most one alert.

Lifecycle transitions:

- Anomaly: `DETECTED -> ACKNOWLEDGED -> RESOLVED`.
- Alert: `OPEN -> ACKNOWLEDGED -> CLOSED`.

Repeated acknowledgement/closure is idempotent; a resolved anomaly or closed alert cannot be reopened.
Invalid transitions return `409`. Resolved anomalies stop appearing in maintenance recommendations.

### External notifications

Set `molinex.notifications.url` and, if required, `molinex.notifications.bearer-token`
to enable the HTTP adapter for the notification provider.
Without an endpoint, external delivery is disabled; alerts remain available in the API.
Delivery failures are logged and do not delete committed alerts. Automatic delivery retries are not implemented.

## Reporting and Analytics

Aligned with US-27 through US-30 and the Reporting Event Storming.

| Method | Route |
| --- | --- |
| GET | `/api/v1/reports/summary?start=2026-11-01&end=2026-11-30` |
| GET | `/api/v1/reports/production?start=2026-11-01&end=2026-11-30` |
| GET | `/api/v1/reports/maintenance?start=2026-11-01&end=2026-11-30` |
| GET | `/api/v1/reports/trends?indicator=temperature&start=2026-11-01&end=2026-11-30` |

Dates are interpreted in UTC and both calendar dates are included.
An inverted period returns `400`. A valid period without data returns an empty result.
Trend queries accept `unit` when the indicator has observations with different units.

Producer-owned handlers publish immutable metric snapshots through the versioned `PublishedMetricEvent` contract.
Reporting consumes those snapshots after commit and stores `metric_projections`; it never queries producer repositories.
This is a projection update, not a business policy issuing a domain command.

Projection identity is `sourceContext + sourceAggregateId + metricName`.
Replayed snapshots do not duplicate metrics. Older events are ignored.
A production correction replaces the original projected weight.
Rows preserve source context, source aggregate identity and dimensions, so unrelated aggregate IDs are not merged.

Reporting compares publication timestamps at the database's microsecond precision. An identical snapshot
at the same timestamp is ignored, while a different snapshot at that timestamp replaces the stored value.
Thus distinct rapid corrections are not discarded merely because the clock returned the same instant.
Strictly older snapshots remain ignored. For distinct snapshots with equal timestamps, the last delivered
snapshot wins; the published contract does not yet provide a producer revision for stronger ordering.

Production and waste weights are normalized to kilograms. Counts, weights and downtime are summed.
Sensor readings and percentages are arithmetic means of their recorded observations; values with different units are not added.
Trend points retain individual observation timestamps.
Open-alert and unresolved-anomaly counts represent the **current** status of events originating in the selected period, not a reconstruction of past status at a chosen instant.

### Existing data and recovery

To build projections for records that existed before this module, start once with:

```text
--molinex.reporting.rebuild-on-startup=true
```

Each producing context republishes snapshots from its own repositories.
Repeated reconstruction replaces projections instead of increasing totals. Remove the flag after reconstruction.
Reconstruction rebuilds metrics; it does not create missing anomalies for historic readings.

Events run in process memory, as specified for this modular monolith.
The commit-to-listener interval is not a durable queue: a crash in that interval requires recovery.
Reporting supports reconstruction; anomaly policies and external notification delivery do not yet have a durable retry/outbox mechanism.

## API documentation and errors

Production follows the guide's CQRS contracts: command interfaces live in `application.commandservices`,
query interfaces in `application.queryservices`, and implementations in `application.internal`.
Queries use `handle(Query)` and return `Optional` for individual lookups or lists for collections.
The same query convention applies to IAM account and role lookups.

Production creation commands return the assigned aggregate ID. Controllers compose command execution
and the corresponding query with `Result.flatMap`; update commands return the updated aggregate.
The shared Result is a sealed Success/Failure interface with map, flatMap, mapError, recover,
toOptional and getOrElse, following the guide. Existing value/error accessors remain compatible with
other contexts while their call sites are migrated.

ResponseEntityAssembler handles success and error responses. Its creation overload preserves the existing
Location header without evaluating resource/location callbacks after a failure.
The former ProductionBatchRegistrationService wrapper and ProductionProblems helper were removed;
the Production command service owns batch validation and the transaction, while its repository owns
identity assignment and domain-event publication.

After replacing an older revision, run `mvnw.cmd clean test` before restarting the application.
This removes obsolete compiled classes from target, including the removed registration wrapper.

### Aggregate events and persistence

ProductionBatch, RawMaterialReception and ProductionRecord extend AbstractDomainAggregateRoot.
Their persistence adapters save and flush the JPA entity, assign the generated identity to the original
aggregate, call its creation hook only for a new resource, then invoke the shared
DomainEventPublisher.publishAndClearEvents. Rehydration does not register creation events.
ProductionRecord.updateDetails registers its update event on the aggregate before the repository saves it.
The original aggregate is returned with its pending-event collection cleared after publication.

Persisted IAM account events use the same repository hook. Authentication retains its separate
application notification because signing in does not persist a user change.

Domain publication occurs inside the save transaction, not after commit. Production's published
integration notifications run after commit. Metric snapshots are prepared before commit and Reporting
updates its read models after commit; rolling back creation or an update produces neither a committed
integration notification nor an updated reporting projection. Events remain in memory, with the
recovery limitations described above.

### Persistence audit dates

JPA auditing is enabled on MolinexPlatformApplication. The shared
AuditableAbstractPersistenceEntity uses AuditingEntityListener, @CreatedDate and @LastModifiedDate.
All three Production persistence entities inherit its created_at and updated_at fields.
The timestamps use Instant, consistently with the other persisted Molinex timestamps.
Existing context-specific identity mappings are preserved.

Creation assigns both dates. A persisted change updates updated_at and preserves created_at;
an unchanged save leaves them intact. They are technical persistence dates, separate from
received_at, registered_at and recorded_at. Domain models and REST resources carry the business dates.
The reception adapter copies business fields onto the managed persistence entity when saving an existing reception.

A fresh database receives the columns through schema creation. For an existing populated MySQL database,
backfill the three Production tables before starting this revision. Historical creation dates are unknown;
the one-time backfill below records the migration time as a baseline. Existing business dates are preserved.

<details>
<summary>One-time MySQL audit-column backfill</summary>

Stop the application first. Run this once against the intended database when both audit columns are absent
from all three Production tables. If the schema already contains any of these columns, inspect it and omit
the corresponding ADD COLUMN clauses. The backend does not run these statements automatically.

```sql
ALTER TABLE raw_material_receptions
    ADD COLUMN created_at DATETIME(6) NULL,
    ADD COLUMN updated_at DATETIME(6) NULL;
ALTER TABLE production_batches
    ADD COLUMN created_at DATETIME(6) NULL,
    ADD COLUMN updated_at DATETIME(6) NULL;
ALTER TABLE production_records
    ADD COLUMN created_at DATETIME(6) NULL,
    ADD COLUMN updated_at DATETIME(6) NULL;

SET @audit_migrated_at = UTC_TIMESTAMP(6);
UPDATE raw_material_receptions
SET created_at = COALESCE(created_at, @audit_migrated_at),
    updated_at = COALESCE(updated_at, created_at, @audit_migrated_at)
WHERE created_at IS NULL OR updated_at IS NULL;
UPDATE production_batches
SET created_at = COALESCE(created_at, @audit_migrated_at),
    updated_at = COALESCE(updated_at, created_at, @audit_migrated_at)
WHERE created_at IS NULL OR updated_at IS NULL;
UPDATE production_records
SET created_at = COALESCE(created_at, @audit_migrated_at),
    updated_at = COALESCE(updated_at, created_at, @audit_migrated_at)
WHERE created_at IS NULL OR updated_at IS NULL;

ALTER TABLE raw_material_receptions
    MODIFY COLUMN created_at DATETIME(6) NOT NULL,
    MODIFY COLUMN updated_at DATETIME(6) NOT NULL;
ALTER TABLE production_batches
    MODIFY COLUMN created_at DATETIME(6) NOT NULL,
    MODIFY COLUMN updated_at DATETIME(6) NOT NULL;
ALTER TABLE production_records
    MODIFY COLUMN created_at DATETIME(6) NOT NULL,
    MODIFY COLUMN updated_at DATETIME(6) NOT NULL;
```

</details>

The OpenAPI contract covers 73 operations.
Responses declare success/error schemas and representative examples with their actual HTTP status.
Error documentation models the flattened ProblemDetail JSON, including `code` and optional `invalidParams`.
A documented example describes a scenario; it does not replace request execution.

## HTTP security

The IAM security adapter follows the Java Learning Center guide's filter, UserDetails service,
entry point and stateless SecurityFilterChain structure under `iam.infrastructure.authorization.sfs`.

Public routes:

- `/api/v1/purchases` and its state/checkout/cancel operations (private X-Purchase-Token recovery credential).
- `POST /api/v1/registrations` (claims a webhook-confirmed paid purchase and creates the initial administrator and mill).
- `POST /api/v1/tokens` (sign in).
- `POST /api/v1/commercial-inquiries` (visitor contact).
- `GET /api/v1/plans` and `GET /api/v1/plans/{code}` (plan catalog).
- `POST /api/v1/payments/stripe/webhook` (authenticated by Stripe signature, timestamp and sandbox payload).
- Swagger UI and OpenAPI resources.

All other business routes require `Authorization: Bearer <token>`. Purchase operations use their separate private recovery credential; a JWT is not required before account creation.
The filter validates the signature, expiration and required claims, then loads the current user.
Deleted, inactive or locked accounts cannot authenticate with an old token.
The security context loads the active IAM account and its current membership in the mill selected by the JWT.
Authorities come from that membership, independently of a stale role claim or a client-supplied header.
Sessions, form login, HTTP Basic and request caching are disabled.
CORS preflight is supported; `molinex.security.allowed-origins` can restrict frontend origins.

The filter chain follows the guide's `anyRequest().authenticated()` boundary and enables method security.
REST controllers use `@PreAuthorize` for Molinex's role permissions. The guide supplies the mechanism;
the roles and operational areas below follow the project report's user stories.
ADMINISTRATOR has transversal operational access; staff accounts are restricted to their assigned area.

| Operations | Allowed roles | Report reference |
| --- | --- | --- |
| Receptions, batches, production processes and production corrections | ADMINISTRATOR, OPERATOR | US-05 to US-08, US-10 |
| Production history | ADMINISTRATOR | US-09 |
| Quality results, rice composition and waste | ADMINISTRATOR, OPERATOR | US-11, US-13, US-14 |
| Yield indicators | ADMINISTRATOR | US-12 |
| Machines and maintenance records | ADMINISTRATOR, TECHNICIAN | US-17 to US-21 |
| Operational readings, anomalies, alerts and maintenance recommendations | ADMINISTRATOR, TECHNICIAN | US-22 to US-26 |
| Operational summary, reports and trends | ADMINISTRATOR | US-27 to US-30 |
| Staff registration, account listings and role assignment | ADMINISTRATOR | US-01, US-03 |
| Grant or revoke memberships in the selected mill | ADMINISTRATOR | IAM access management |
| Request and view subscriptions, cancel pending requests and schedule paid cancellation in the selected mill | ADMINISTRATOR | Commercial Engagement |
| Own profile | All three authenticated roles | US-04 |

An authenticated account outside the allowed roles receives a localized 403 ProblemDetail with
code AUTHORIZATION_ERROR. An unauthenticated request receives 401. Current membership roles are loaded from IAM
on every request, so reassignment revokes the former permissions even when the client keeps its existing JWT.
The role restrictions are enforced at the REST boundary; internal ACL calls and event consumers retain
their application contracts.

Customer registration is public through `POST /api/v1/registrations` and creates the initial mill administrator.
Staff registration through `POST /api/v1/users` requires an administrator of the selected mill.
There are no default users or passwords; application credentials differ from MySQL connection credentials.

Set `JWT_SECRET` to a private random value containing at least 32 UTF-8 bytes before using login.
Keep this value stable across restarts if existing tokens should remain valid.

To exercise protected routes from Swagger:

1. Execute `POST /api/v1/tokens` with the account's email and application password; provide `millId` to select a mill when needed.
2. Copy the returned `token` value.
3. Click **Authorize**, paste the token without adding the `Bearer ` prefix, then confirm.
4. Execute a protected operation. An absent, invalid or expired token yields `401`.

The OpenAPI contract defines `bearerAuth`, marks protected operations and documents `401` with a matching example.
All 58 role-protected operations also document `403` and its actual ProblemDetail schema and example.
The JWT filter is installed once inside the security chain, avoiding duplicate servlet registration.

## Staff accounts and profiles

Commands, queries, Result/ApplicationError, REST resources and assemblers follow the Java guide's layering.
User creation and profile/role changes persist through the existing IAM repository and publish domain events.
Responses expose account data without password hashes or plaintext passwords.

| Method | Route | Access |
| --- | --- | --- |
| POST | `/api/v1/users` | Administrator |
| GET | `/api/v1/users` | Administrator |
| GET | `/api/v1/users/{id}` | Administrator |
| PUT | `/api/v1/users/{id}/role` | Administrator |
| GET | `/api/v1/roles` | Administrator |
| GET | `/api/v1/users/me` | Authenticated account, own profile |
| PUT | `/api/v1/users/me` | Authenticated account, own profile |
| POST | `/api/v1/memberships` | Administrator of the selected mill |
| DELETE | `/api/v1/memberships/{userId}` | Administrator of the selected mill |

Registration accepts `email`, `password`, `fullName` and `role`.
Roles are `ADMINISTRATOR`, `TECHNICIAN` and `OPERATOR`.
Each membership stores its role as an enum; no separate roles table needs seeding.
Duplicate email returns 409; invalid fields or an unknown role return 400.
BCrypt's maximum of 72 UTF-8 bytes is checked before hashing.
The profile update accepts only `fullName`; extra fields such as `role`, `id` or `email` are rejected.
Role changes are evaluated from the current membership on each request, including requests carrying an older JWT.
Staff lists and account lookups are restricted to the selected mill. An account can have different roles in different mills.
For an already registered email, use `POST /api/v1/memberships` with `email` and `role` to grant access to the selected mill.
Deleting a membership revokes only that mill's access. The original mill owner retains administrator membership.

### Customer onboarding and initial data

The backend does not automatically load demonstration records into MySQL.
New customers first select a published plan, reserve a purchase through `POST /api/v1/purchases`
and open its checkout. Keep the same private `X-Purchase-Token` to recover the purchase.
Only a verified Stripe webhook can confirm payment; a return-page redirect cannot activate it.

After the purchase becomes PAID, submit `POST /api/v1/registrations` with `email`, `password`,
`fullName`, `millName`, `companyName`, `purchaseId` and `purchaseToken`. Use the real purchase
identifier and its private recovery token. Do not publish either the token or account password.

Registration reserves the account, mill, ADMINISTRATOR membership and purchase ownership together.
A separate tenant-scoped transaction fulfills the paid subscription and marks the purchase REGISTERED.
This separation respects the JPA tenant session boundary. If fulfillment is interrupted, repeat the
same purchase registration to resume the reserved identities, rather than creating duplicates.
No subscription features are granted before successful paid fulfillment. Passwords use BCrypt;
the response returns userId/millId and a Location header without credentials.

After registration, sign in and select the mill. Create staff through `POST /api/v1/users` using
its administrator. Operators and technicians join that mill without buying individual plans.
Existing customers manage subscriptions through the authenticated subscription routes.
Use a legitimately paid Enterprise sandbox plan to demonstrate all seven contexts; Basic and
Professional intentionally expose fewer features.
Create operational data through the REST API in this order:

1. Raw-material reception, production batch and production record.
2. Quality assessment and waste record referencing the production record.
3. Machine, then its preventive or corrective maintenance records.
4. Operational readings referencing a machine; anomaly/alert policies use configured thresholds.

Reporting projections are generated by the source events; they are not manually inserted as aggregates.
For data that predates reporting, use the reconstruction flag described above.
Automated tests use disposable H2 data by default. MySQL verification uses an isolated database;
it does not populate the user's existing database. Operational verification fixtures are test data,
not a public payment-activation route or default application users.

### Mill selection and isolation

`GET /api/v1/mills` lists the authenticated account's mills and roles. `GET /api/v1/mills/{id}` returns
an accessible mill; other mills return 404. `POST /api/v1/mills` creates another mill and grants the account
its initial administrator membership. Companies are currently represented by the mill's company name.

Signing in with one membership selects that mill automatically. With several memberships, a login without
`millId` returns an identity token with null `millId` and role. It can access the account's mills and own profile;
operational and staff-administration requests require a selected-mill token. Sign in again with the chosen
`millId` to obtain one. A revoked membership or inactive selected mill invalidates the existing scoped token.

All 12 operational persistence tables use a server-assigned mill discriminator through Hibernate @TenantId.
Repositories scope reads, identifier lookups and writes to that mill. Request bodies and X-Mill-Id headers
cannot override it. Users, mills, membership definitions and public commercial inquiries have their own
IAM or public access boundaries. Membership is a value owned by User and persisted in user_memberships.
Mill is an independent aggregate in IAM; no additional bounded context was introduced.

PublishedMetricEvent version 2 carries millId. Reporting binds that mill before opening its projection
transaction; reconstruction iterates active mills with a separate scope and transaction for each.
An active transaction cannot switch mills. A missing scope cannot persist operational rows.

Mill ACTIVE status governs tenancy admission. Confirmed payments update the subscription status;
each operational request also checks the paid period and the selected plan's benefits.

### Plans and mill subscriptions

Commercial Engagement owns the public catalog and the Subscription aggregate. IAM continues to own mills
and memberships. Subscription stores a mill identifier without an IAM entity association or cross-context FK.

| Method | Route | Access and behavior |
| --- | --- | --- |
| GET | `/api/v1/plans` | Public comparison of Basic, Professional and Enterprise |
| GET | `/api/v1/plans/{code}` | Public plan details; unknown code returns 404 |
| POST | `/api/v1/subscriptions` | Selected-mill administrator; requests a pending subscription |
| GET | `/api/v1/subscriptions` | Selected-mill administrator; own mill's subscription history |
| GET | `/api/v1/subscriptions/current` | Selected-mill administrator; current subscription or 404 |
| GET | `/api/v1/subscriptions/{id}` | Selected-mill administrator; other mills' identifiers return 404 |
| DELETE | `/api/v1/subscriptions/{id}` | Selected-mill administrator; cancels only a pending subscription, preserving history |

Basic includes the operational dashboard, production records and quality indicators. Professional adds lot
traceability, maintenance management, alerts and recommendations. Enterprise adds advanced reports,
operational trends and scalable support. Every plan returns all nine features with an `included` flag.
Labels, descriptions and quotation messages use `Accept-Language: en` or `es`; unsupported languages fall back to English.

The catalog publishes these initial monthly prices per mill in Peruvian soles:

| Plan | Price per mill/month | Commercial scope |
| --- | --- | --- |
| Basic | PEN 99.00 | Core production and quality tools |
| Professional | PEN 199.00 | Core tools plus traceability, maintenance and alerts |
| Enterprise | PEN 349.00 | Professional tools plus advanced reports, trends and scalable support |

These are the initial Molinex pricing decisions, not a measured willingness-to-pay study.
The subscription covers the selected mill; this catalog does not charge per staff account.
All three plans return their price, `quotationRequired: false` and `quotationMessage: null`.
The catalog is read-only server configuration; it needs no manual database seed.

Prices reside in `src/main/resources/application.properties` and apply to every Spring profile.
Override these three properties together through external Spring configuration when changing a plan:

```properties
molinex.commercial.prices.basic.amount=99.00
molinex.commercial.prices.basic.currency=PEN
molinex.commercial.prices.basic.billing-period=MONTHLY
```

Use `professional` or `enterprise` for other plans; `YEARLY` is also supported. An incomplete or invalid
configured tariff prevents startup. `src/main/resources/commercial-prices.example.properties` contains
commented override examples. Supply overrides in an external properties file and load it with
Spring's `spring.config.additional-location`; that example is not loaded automatically.
Sample prices in tests are disposable fixtures, not published business prices.

The request body accepts only `{"planCode":"BASIC"}`. The server assigns ownership, status, dates, price,
currency, period and features. It preserves these conditions as an immutable subscription snapshot.
Unknown request fields are rejected. A subscription starts in `PENDING_PAYMENT` with no paid access;
there is no public activation endpoint. The aggregate registers its domain events and the repository
publishes and clears them after persistence, using the same pattern as Production and IAM.

`subscriptions` uses the same mill discriminator as the operational tables. A unique `(mill_id,current_slot)`
constraint admits one pending/active/past-due subscription per mill, including simultaneous requests;
additional requests return 409. Canceled/expired entries release the current slot and remain in history.
Canceling a paid subscription through the pending-only endpoint returns 422.

Sandbox checkout and verified payment notifications are connected through application ports and a Stripe REST
adapter. Operational requests require the existing role permission and an active subscription whose paid
period and frozen benefits cover the operation. Missing, pending, past-due, terminal or out-of-period
subscriptions receive 403. Registration, IAM, the public catalog and subscription/payment management stay
available so a customer can purchase or recover access. No payment provider credentials are included.

Commercial exposes a primitive access decision through `CommercialContextFacade`. Each operational
context consumes it through its own application ACL, without importing Commercial domain or persistence
models. Decisions read the selected mill's current subscription on each request; JWTs do not carry plan
permissions that could become stale.

| Benefit | Protected operational endpoints |
| --- | --- |
| Production records | Receptions, batches and production records |
| Quality indicators | Quality results, waste, rice composition and yield indicators |
| Operational dashboard | Operational summary and operational readings |
| Lot traceability | Production history |
| Maintenance management | Machinery and maintenance records |
| Alerts and recommendations | Anomalies, alerts and maintenance recommendations |
| Advanced reports | Production and maintenance reports |
| Operational trends | Metric trends |

`GET /api/v1/subscription-access` returns the selected mill's active benefit flags to any of its
authenticated members, without prices, payment references or billing details. The frontend combines
these flags with the account role; the server still authorizes every operation.

The existing role restrictions still apply to each endpoint. Scalable support is a published service
benefit, not an additional operational API endpoint.

### Cancel a paid subscription

`PUT /api/v1/subscriptions/{id}/cancellation` requires the selected mill's administrator. It accepts no
body or `{}` and rejects client-supplied dates, ownership, prices or states. Active and past-due paid
subscriptions can stop renewal; pending subscriptions continue to use the existing DELETE endpoint.

The adapter first validates the provider subscription against the durable checkout correlation and frozen
contract, sets only Stripe's `cancel_at_period_end=true`, then reads fresh confirmation. It does not request
an immediate cancellation, new charge or proration. A confirmed schedule returns 200 with the subscription's
`cancellationScheduled` and `cancellationEffectiveAt`. Active access remains bounded by the paid period;
scheduling never restores access to a past-due subscription. The current slot remains reserved until a
terminal provider state is confirmed.

Repeated requests reuse an already confirmed provider schedule. Ambiguous provider failures return 503
without inventing a local cancellation. A local persistence failure rolls back, and a retry reconciles
the provider's existing result. Signed notifications synchronize schedule changes and final termination.

### Stripe sandbox checkout

`POST /api/v1/subscriptions/{id}/checkout` requires the selected mill's administrator and a pending subscription.
It accepts no body or `{}`; other fields are rejected. The response is 201 with `sessionId`, `url` and
`expiresAt`. Open `url` to pay through Stripe-hosted Checkout. Card data is entered on Stripe, not Molinex.

The server sends the frozen subscription price, currency, billing period and quantity of one to Stripe.
An intent in `subscription_checkouts` is committed before the external call. Retries use that intent's
same idempotency key; a saved open session is reused. Keep the configured return URLs stable until in-flight
checkouts are resolved. Ambiguous requests with no saved session older than 20 hours return 503 for
reconciliation instead of risking another payment after the provider's idempotency retention window.
Provider requests have a five-second connection timeout and a thirty-second request timeout. A timeout
returns an unavailable result; a retry keeps the persisted operation key instead of creating a new intent.

`POST /api/v1/payments/stripe/webhook` consumes Stripe snapshot notifications. It verifies the HMAC-SHA256
signature against the unmodified body, accepts valid rotating `v1` signatures and enforces a five-minute
timestamp tolerance. Live-mode and connected-account events are rejected. The raw event is not retained.
The endpoint does not use a bearer token. Its signature is required even for repeated deliveries.

For an owned event, the handler resolves the durable correlation key, selects its mill and locks the scoped
subscription before opening any business update. It retrieves the current checkout and subscription from
Stripe; the REST adapter pins API version `2025-06-30.basil`. Snapshot notifications use stable IDs and
metadata for routing, so compatible snapshots from newer endpoint versions can be accepted.

Activation requires an active provider subscription and its latest fully paid invoice, matching the exact
contract amount, currency, one recurring item, price identity and current billing period. An older paid
invoice does not unlock a new period. Browser return URLs never activate subscriptions.
The current adapter supports the configured fixed-price, single-item plans; discounts, credits, trials,
proration, tax additions and externally edited plan conditions are not part of this checkout flow.

`payment_event_receipts` commits the processed event ID atomically with the subscription update. Duplicates
are acknowledged without replaying transitions. Processing failures return 503/500 so delivery can retry;
unknown or unrelated authenticated events return 200. An invoice that arrives before checkout binding is
retried. Current provider state resolves out-of-order deliveries. Expired sessions release pending slots;
renewals extend confirmed periods, failed renewals mark subscriptions PAST_DUE, and terminal subscriptions cannot
be reactivated by a late notification.

Canceling a pending subscription first confirms that its Stripe session has expired. A completed session
cannot be canceled through the pending-only endpoint; payment confirmation must finish first. If provider
expiry cannot be confirmed, local cancellation is rolled back and returns 503.

To connect your sandbox, set these variables in the application's IntelliJ run configuration or the
PowerShell session that launches the application:

```text
STRIPE_ENABLED=true
STRIPE_SECRET_KEY=<sandbox secret API key>
STRIPE_WEBHOOK_SECRET=<endpoint signing secret>
STRIPE_SUCCESS_URL=http://localhost:5173/subscriptions?payment=success
STRIPE_CANCEL_URL=http://localhost:5173/subscriptions?payment=canceled
```

Use the actual frontend return URLs when integrating the UI. HTTPS is required outside localhost.
`.env.example` is a reference; Spring does not automatically load a copied `.env` file. The Compose files
forward these variables to the API container when supplied through Compose configuration. Keys stay outside
the source tree. Enabling Stripe with live keys or invalid return URLs prevents startup. Disabled Stripe
returns localized 503 responses and never simulates a payment.

Claimable Stripe sandboxes can issue restricted `rkcs_test_` keys. These are accepted alongside
`sk_test_` and `rk_test_` sandbox keys. Live key variants remain rejected.

Register the snapshot webhook in Stripe Workbench, or forward local events using Stripe CLI:

```text
stripe listen --events checkout.session.completed,checkout.session.expired,invoice.paid,invoice.payment_failed,customer.subscription.updated,customer.subscription.deleted --forward-to http://localhost:8080/api/v1/payments/stripe/webhook
```

Use the signing secret printed by that listener for `STRIPE_WEBHOOK_SECRET`, then restart the application.
Use your running API port when overriding the local default. Configure snapshot events, not thin
notifications. Enable the six event types listed in the command. REST requests to Stripe use the pinned
version; selecting the same version in Workbench makes the payload format predictable.

To verify the flow:

For an existing account (new customers use the purchase-before-registration flow above):

1. Sign in and select a mill, then authorize Swagger with its administrator token.
2. Create a subscription with `POST /api/v1/subscriptions` and the chosen `planCode`.
3. Call its checkout endpoint and open the returned hosted URL.
4. Complete the sandbox card payment and allow the signed webhook to arrive.
5. Query `/api/v1/subscriptions/current` and confirm `ACTIVE` and the paid period.
6. Repeat the same event delivery; the receipt and transition must remain unique.

Automated verification uses a loopback HTTP simulator and signed synthetic events. Connected sandbox
verification created and reused the Basic monthly PEN 99.00 hosted checkout, completed a manual test
card payment, and confirmed a paid invoice and active provider subscription. The temporary local
listener was offline for the original completion. After restoring the checkout binding, a metadata-only
update generated a new signed `customer.subscription.updated` notification. The endpoint returned 200
and activated the local subscription with the provider's paid billing period. Return-page navigation
was not used as payment confirmation. Sandbox credentials and operational data remain outside this
source package.

The same connected Basic subscription also passed the paid-cancellation flow: Stripe confirmed
`cancel_at_period_end=true`, its signed update returned 200, and the local subscription remained
ACTIVE through the paid period ending on 2026-12-28. Repeating the cancellation preserved that date.
The benefits reader exposed the three Basic features, production access returned 200, and maintenance
access returned 403. An independently restored database checkpoint retained the confirmed schedule.

### Existing-database upgrade

The integration verification uses fresh H2 schemas. A populated MySQL schema requires an explicit ownership
migration before this revision is started against it. Hibernate schema updates do not infer ownership.

- Create the intended mills and map existing accounts to user_memberships; the former users.role column becomes a per-mill membership role.
- Backfill users.version for existing accounts and retire the old non-null users.role column after membership migration.
- Assign mill_id consistently across linked Production, Quality, Assets, Intelligence and Reporting rows; resolve every existing row's owner before enforcing non-null columns.
- Replace the former global batch-code, machine-code and projection uniqueness constraints with their mill-scoped counterparts.
- Preserve the existing audit dates and business data. The Production audit-column backfill above covers only audit dates.

There is no automatic default tenant or ownership backfill. No migration was executed against the user's MySQL database.

## Validation

```powershell
.\mvnw.cmd test
```

Tests use H2 and MockMvc, including registered servlet filters.
The Mockito agent is configured in Maven for current Java versions; no helper script is needed.
The integration fixtures use real signed test JWTs and all registered filters. Ten HTTP-security test methods cover public routes, unauthorized requests, token validation, current account status, stateless requests, CORS, method security and OpenAPI.
The suite also covers existing flows, event policies, lifecycle rules, translations, projection corrections,
duplicate/older events, rollback, reconstruction, date boundaries, units and module dependencies.

## Next integration steps

The backend passed local MySQL verification. Next, connect the frontend to the API and verify the
combined flows locally. Configure and verify Azure deployment after that integration is complete.
Reusing a populated database requires the ownership migration described above; a fresh independent
database uses the existing Hibernate schema-update configuration.
Machine thresholds and external providers remain environment-specific configuration. The local
verification explicitly supplied the illustrative rules from `intelligence-rules.example.properties`.


## Validation status

The current revision passed `mvnw.cmd clean verify`: **224 tests, 0 failures, 0 errors, 0 skipped**.
This includes ten HTTP-security tests, ten staff-management tests, eleven guide-style i18n tests,
five HTTP domain-validation i18n tests and the OpenAPI contract checks
for the explicit Accept-Language parameter on all 69 operations.
Five railway tests verify composition, short-circuiting, error mapping, recovery and failed-response callbacks.
Production tests also cover database conflicts without event publication and missing resources after creation.
HTTP integration checks verify the Location header on all three Production creation endpoints.
Eight Production event integration tests verify generated identities, cleared event queues, hydration,
updates, database conflicts, transaction rollback and rapid reporting corrections.
They also verify that equal-time corrections replace the snapshot while identical duplicates and older events are ignored.
Four persistence-auditing tests use a controlled Spring Data audit clock to verify initial dates on all three
Production tables, modification dates, unchanged saves, reconstructed receptions and transaction rollback.
Eight operational-authorization tests verify operator and technician business flows, cross-area denials,
administrator access, unchanged data after rejected writes, immediate role revocation with an existing JWT,
localized 403 responses and documentation on all 58 role-protected operations.
Ten customer/mill integration tests cover atomic onboarding, staff membership, independent mill roles,
revocation, explicit mill selection, cross-mill identifiers and references, generated anomalies/alerts,
reporting reconstruction and attempted scope overrides through bodies or headers.
Two persistence-isolation tests cover identifier/list/existence queries, missing-scope writes and
rejection of a mill switch inside an active transaction.
Tests ran with H2, MockMvc, signed JWTs and the registered security filters.
Seven existing integration tests were also rerun successfully against MySQL 8.4.9 in three isolated
schemas. These are part of the 213 tests above, not seven additional test methods.
The running API passed 48 HTTP checks covering all seven contexts, authenticated roles, mill isolation,
ES/EN validation, CORS, pending-subscription lifecycle, source events and reporting projections.
After restarting MySQL and launching `MolinexPlatformApplication` with the `dev` profile, 23 further
HTTP checks confirmed persisted data, permissions and unchanged results in all four reports.
All 19 table row counts were preserved. Swagger returned 200 and exposed 69 operations.
Operational checks used explicit Enterprise test fixtures in the isolated database with external
payments disabled; connected Stripe payment and cancellation verification is described separately above.
No existing user database, global environment settings or Azure deployment was changed.

The i18n checks cover Jakarta field validation, actual domain guards, errors carried by Result,
malformed requests, conflict context, unsupported-language fallback and missing translation keys.
Both application catalogs contain 244 matching keys; both Jakarta catalogs contain 13 matching keys.
Domain guards have no ResourceBundle or request-locale dependency.

Commercial tests verify exact currency units, immutable terms, cumulative plan benefits,
published monthly prices, bilingual public catalog, OpenAPI security, domain lifecycle, pending cancellation/history,
server-owned fields, role checks, cross-mill isolation, rollback, trusted payment-state transitions and
concurrent requests against the unique current-subscription constraint.

Thirty-two Stripe tests verify signature integrity, timestamp tolerance, sandbox settings, REST form
parameters, exact paid terms/periods, safe error handling, durable idempotency, role/mill isolation,
binding races, paid activation, expiry, renewal, out-of-order events, pending cancellation, rollback and
simultaneous duplicate deliveries and a delayed provider response. The catalog suite also checks
disabled-payment behavior. Claimable sandbox test keys are accepted; live keys remain rejected.

Nine entitlement HTTP tests exercise the actual role and tenant filters with unpaid, pending, paid,
expired-period, past-due and terminal subscriptions; all three benefit sets; cross-mill claims; localized
denials; and unchanged data after rejected writes. Legacy operational fixtures explicitly provide a paid
Enterprise subscription. New purchase and entitlement scenarios start without a subscription.
Cancellation tests cover paid-period boundaries, silent hydration, provider confirmation, idempotent
scheduling, permissions, client-field rejection, rollback/retry and signed terminal notifications.
