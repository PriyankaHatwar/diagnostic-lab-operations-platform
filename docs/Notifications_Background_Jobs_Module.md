# Module 6 — Notifications & Background Jobs

## 1. Business Story

The Diagnostic Lab Operations Platform must notify relevant users when important business events occur.

The first use case is Report Released.

When an organization admin releases a report:
- The patient receives an email saying the report is available.
- Active Organization Admin users receive an in-app notification.
- Email processing happens in the background so the report-release API does not wait for SMTP delivery.

The email does not contain diagnostic results or report contents.

## 2. Notification Channels

| Channel | Scope | Status |
|---|---|---|
| Email | Patient's registered email | Implemented |
| In-app | Active Organization Admin memberships | Implemented |
| SMS | Future enhancement | Deferred due to provider and message costs |

## 3. Report Release Flow

1. Organization Admin releases a report.
2. `ReportService` saves the report as RELEASED.
3. `ReportReleasedEvent` is published.
4. `@TransactionalEventListener(AFTER_COMMIT)` receives the event after the database transaction commits.
5. `NotificationCreationService` creates notification records.
6. Email notifications are stored as PENDING.
7. In-app notifications are stored as SENT and become available through the API.
8. `NotificationScheduler` periodically invokes `NotificationProcessorService`.
9. The processor attempts email delivery and updates notification status.

## 4. Main Implementation Components

| Component | Responsibility |
|---|---|
| `ReportReleasedEvent` | Carries organization, report and order IDs |
| `ReportReleasedEventListener` | Handles the event after transaction commit |
| `NotificationCreationService` | Creates email and in-app notification records |
| `NotificationEmailService` | Delegates notification email sending |
| `NotificationProcessorService` | Processes pending emails and retry attempts |
| `NotificationScheduler` | Triggers background processing |
| `NotificationService` | Retrieves in-app notifications and marks them as read |
| `NotificationController` | Exposes notification APIs |
| `NotificationAttempt` | Stores individual email delivery attempts |

## 5. Email Retry Policy

The current retry policy allows a maximum of three attempts.

| Attempt | On failure |
|---|---|
| 1 | Retry after 1 minute |
| 2 | Retry after 5 minutes |
| 3 | Mark notification as FAILED |

Successful delivery changes the notification status to SENT.

Each attempt is recorded in `notification_attempts`.

## 6. In-App Notification APIs

Base URL:

`/api/v1/organizations/{organizationId}/notifications`

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/organizations/{organizationId}/notifications` | Get current admin's in-app notifications |
| PATCH | `/api/v1/organizations/{organizationId}/notifications/{notificationId}/read` | Mark a notification as read |

Both endpoints require authentication and Organization Admin authorization.

A user can only access notifications belonging to their active organization membership.

## 7. Database Changes

Flyway migration:

`V6__enhance_notifications_for_in_app.sql`

Changes include:
- Added support for the IN_APP channel.
- Added `recipient_membership_id`.
- Added `read_at`.
- Updated recipient validation for email, SMS and in-app records.
- Added a foreign key to organization memberships.
- Added an index for in-app notification queries.

Existing notification and notification-attempt tables are reused.

## 8. Security and Reliability

Implemented:
- Organization Admin authorization.
- Organization-scoped notification access.
- Membership-level ownership check when marking notifications as read.
- Idempotency keys for report-release notifications.
- Email attempt history.
- Retry scheduling.
- Email content excludes diagnostic results.

## 9. Testing Performed

- Notification creation for report release.
- Email and in-app notification records verified in the database.
- Get in-app notifications — HTTP 200.
- Mark notification as read — HTTP 200.
- Cross-organization notification access — HTTP 403.
- Cross-organization notification update — HTTP 403.
- Email retry success and failure scenarios covered by unit tests.
- Notification service tests passed.
- `mvn clean test` completed successfully.

Same-organization access between two different admin memberships has not yet been tested.

Actual SMTP delivery has not yet been verified.

## 10. Current Limitations and Future Improvements

- The event listener uses in-process Spring application events. A process crash after the report transaction commits but before notification creation may lose the event. A transactional outbox can improve durability.
- The current email processor does not yet provide safe multi-instance job claiming or locking.
- SMTP calls currently occur inside the processor's transaction. This should be refactored to avoid holding database transactions during network calls.
- Retry classification can be improved to distinguish transient failures from permanent failures.
- SMS is deferred.
- Actual email delivery testing remains pending.

## 11. Important Technical Concepts

- Spring application events
- `@TransactionalEventListener`
- Transaction commit and rollback
- Asynchronous background processing
- `@Scheduled`
- Retry and backoff
- Idempotency
- Notification status lifecycle
- Multi-tenant authorization
- Database indexes and foreign keys