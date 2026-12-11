# Audit Management Module

## 1. Business Story

A diagnostic lab platform handles important business operations such as patient registration, test order creation, sample processing, result verification, and report release.

The organization needs a record of important actions to understand:

- Who performed an action?
- Which business entity was affected?
- What action was performed?
- When did the action happen?
- What was the relevant status before and after the action?

The Audit Management module maintains an append-only history of important business activities.

## 2. Purpose

The main purpose is to provide traceability and accountability across the platform.

Audit records help organization administrators review important activities and investigate unexpected changes.

## 3. Technology

- Java 21
- Spring Boot 3.5.7
- Spring Data JPA
- MySQL 8.4
- Spring Security
- JWT Authentication
- Maven

## 4. Database Design

The module uses the existing `audit_logs` table created in the initial database migration.

Important columns:

| Column | Purpose |
|---|---|
| id | Unique audit record ID |
| organization_id | Organization associated with the action |
| actor_user_id | User who performed the action |
| action | Business action performed |
| entity_type | Type of affected entity |
| entity_id | ID of affected entity |
| old_values | Relevant previous values |
| new_values | Relevant new values |
| ip_address | IP address field |
| created_at | Audit record creation timestamp |

JSON columns store relevant old and new values.

## 5. Audit Events Integrated

The following business operations generate audit records:

| Module | Audit action |
|---|---|
| Organization | ORGANIZATION_CREATED |
| Organization | ORGANIZATION_UPDATED |
| Branch | BRANCH_CREATED |
| Branch | BRANCH_UPDATED |
| Patient | PATIENT_CREATED |
| Patient | PATIENT_ACTIVATED |
| Patient | PATIENT_DEACTIVATED |
| Test Order | TEST_ORDER_CREATED |
| Sample | SAMPLE_PROCESSING_STARTED |
| Sample | SAMPLE_REJECTED |
| Sample | SAMPLE_CANCELLED |
| Result | RESULT_ENTERED |
| Result | RESULT_VERIFIED |
| Result | RESULT_CORRECTED |
| Report | REPORT_RELEASED |

Only relevant business information is recorded. Sensitive patient details and diagnostic values are not copied into audit records.

## 6. Architecture

The module follows the layered architecture:

- **Controller:** Receives audit log requests.
- **Service:** Handles audit record creation and retrieval.
- **Repository:** Reads and writes audit records.
- **Entity:** Maps the `audit_logs` database table.
- **DTO:** Returns audit information through API responses.

Other business services use `AuditService` to record important actions.

Audit creation participates in the business transaction. If the business transaction rolls back, its audit record also rolls back.

## 7. Security

- JWT authentication is required.
- Only authorized Organization Admin users can read audit logs.
- Organization membership is checked before retrieving records.
- Queries are scoped to the requested organization.
- Actor user ID is obtained from the authenticated security context, not from caller input.
- No update or delete API is provided for audit records.

## 8. API

### Get Audit Logs

**Method:** GET

**Endpoint:**

`/api/v1/organizations/{organizationId}/audit-logs`

**Query parameters:**

| Parameter | Description | Default |
|---|---|---|
| page | Page number | 0 |
| size | Records per page | 10 |
| action | Filter by action | Optional |
| entityType | Filter by entity type | Optional |
| startDate | Start date and time | Optional |
| endDate | End date and time | Optional |

Maximum page size: 100.

Results are sorted by creation time in descending order.

### Example

`GET /api/v1/organizations/9/audit-logs?page=0&size=10`

### Read Response

The API returns paginated audit records with metadata such as total elements, total pages, page number, and page size.

## 9. Validation

The API validates:

- Page number must not be negative.
- Page size must be between 1 and 100.
- Start date must not be later than end date.

Invalid input returns HTTP 400 Bad Request.

## 10. Testing

The following checks were performed:

| Scenario | Expected result |
|---|---|
| Get audit logs | 200 OK |
| Filter by action | 200 OK |
| Filter by entity type | 200 OK |
| Filter by date range | 200 OK |
| Invalid date range | 400 Bad Request |
| Negative page number | 400 Bad Request |
| Page size greater than 100 | 400 Bad Request |
| Valid pagination | 200 OK |
| Automated Maven tests | BUILD SUCCESS |

## 11. Current Limitations

- IP address capture is not integrated; the field currently remains null.
- System or scheduled-job actors are not supported yet.
- Audit creation uses the same database transaction as the business operation; there is no independent durable audit delivery mechanism.
- Database-level immutability and additional audit retention policies are not implemented.
- Access by a non-admin user still needs a dedicated runtime verification.

## 12. Future Improvements

- Capture the actual client IP address.
- Support system actors for background jobs.
- Introduce audit retention and archival policies.
- Consider stronger database-level protection against audit record modification.
- Add dedicated authorization integration tests.

## 13. Business Value

The Audit Management module improves traceability and accountability by maintaining a history of important business operations.

It helps organization administrators understand who performed important actions and when those actions occurred.