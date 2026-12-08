# Sample Lifecycle Management

## 1. Overview

Sample Lifecycle Management is the third part of Module 3: Test Order & Sample Lifecycle.

It manages the registration, tracking, accessioning, processing, rejection, and cancellation of laboratory samples associated with test orders.

A single test order can contain multiple test items and can have multiple samples. Each sample can be associated with one or more order items belonging to the same test order.

## 2. Business Objectives

- Register samples against existing test orders.
- Support multiple samples for one test order.
- Associate samples with one or more order items.
- Validate sample types against configured diagnostic tests.
- Track sample lifecycle statuses.
- Prevent invalid status transitions.
- Maintain organization-level tenant isolation.

## 3. Package Structure

Main package: `com.diagnosticlab.sample`

| Package | Responsibility |
|---|---|
| `domain` | Sample and SampleOrderTest entities |
| `repository` | Database access |
| `dto` | Request and response objects |
| `service` | Business logic and validations |
| `controller` | REST API endpoints |

## 4. Database Design

The implementation reuses two existing database tables created by the initial Flyway migration.

No new database migration was required.

### 4.1 samples

Stores sample information.

Important columns:

- `id`
- `organization_id`
- `order_id`
- `sample_code`
- `sample_type`
- `status`
- `collected_at`
- `accessioned_at`
- `rejection_reason`
- `created_at`
- `updated_at`

Important constraints:

- Unique sample code within an organization.
- Organization and order relationship enforced through a composite foreign key.
- Database check constraint for allowed sample statuses.

### 4.2 sample_order_tests

Maps samples to test order items.

Important columns:

- `id`
- `organization_id`
- `order_id`
- `sample_id`
- `order_test_id`
- `created_at`

A unique constraint on `(organization_id, sample_id, order_test_id)` prevents duplicate associations.

### 4.3 Relationship

One test order can have multiple samples.

One sample can be associated with multiple order items.

The `sample_order_tests` table maintains this association.

## 5. Entity Classes

### Sample.java

Location: `com.diagnosticlab.sample.domain.Sample`

Responsibilities:

- Represents a laboratory sample.
- Stores sample code, type, status, and timestamps.
- Stores the organization and test order identifiers.
- Maintains creation and update timestamps.

### SampleOrderTest.java

Location: `com.diagnosticlab.sample.domain.SampleOrderTest`

Responsibilities:

- Associates a sample with an order item.
- Stores organization, order, sample, and order item identifiers.
- Prevents duplicate sample-order-item associations through the database constraint.

## 6. API Endpoints

All endpoints require authentication and organization-level authorization.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/organizations/{organizationId}/samples` | Create a sample |
| GET | `/api/v1/organizations/{organizationId}/samples/{sampleId}` | Get sample details |
| GET | `/api/v1/organizations/{organizationId}/orders/{orderId}/samples` | Get samples for an order |
| PATCH | `/api/v1/organizations/{organizationId}/samples/{sampleId}/status` | Update sample status |

### 6.1 Create Sample

Request fields:

- `orderId`
- `sampleCode`
- `sampleType`
- `collectedAt`
- `orderTestIds`

The request must contain at least one order item ID.

### 6.2 Get Sample Details

Returns sample information and its associated order item IDs.

### 6.3 Get Samples by Order

Returns samples associated with the requested test order within the specified organization.

### 6.4 Update Sample Status

Accepts a new status and, when rejecting a sample, a rejection reason.

## 7. Business Validations

The service performs the following validations:

1. The authenticated user must have Organization Admin authorization.
2. The test order must belong to the requested organization.
3. Every order item must belong to the same organization and test order.
4. Cancelled order items cannot be associated with a new sample.
5. The sample type must match the configured sample type of each linked diagnostic test.
6. At least one order item must be provided.
7. Duplicate order item IDs in the request are rejected.
8. Sample codes must be unique within an organization.
9. Sample retrieval uses organization-scoped repository queries.
10. Rejection requires a reason.

## 8. Sample Status Lifecycle

Supported statuses:

- `COLLECTED`
- `ACCESSIONED`
- `IN_PROCESS`
- `REJECTED`
- `CANCELLED`

### Allowed Transitions

| Current Status | Allowed Next Status |
|---|---|
| COLLECTED | ACCESSIONED, REJECTED, CANCELLED |
| ACCESSIONED | IN_PROCESS, REJECTED, CANCELLED |
| IN_PROCESS | REJECTED, CANCELLED |
| REJECTED | None |
| CANCELLED | None |

Important rules:

- A sample cannot move backwards in its lifecycle.
- Rejected and cancelled samples are terminal.
- A rejection reason is mandatory when changing status to `REJECTED`.
- `accessionedAt` is set when the sample is accessioned.

## 9. Security and Tenant Isolation

The implementation uses existing application security mechanisms.

Implemented controls:

- JWT authentication.
- Organization Admin authorization through `OrganizationService.verifyOrganizationAdmin(organizationId)`.
- Organization-scoped repository queries.
- Validation that orders and order items belong to the requested organization.
- Request validation through DTO constraints.
- Database constraints for important relationships and uniqueness rules.

The implementation uses synthetic data and does not establish formal HIPAA compliance.

Additional controls such as sample collection audit history, collector identity tracking, and barcode hardware integration are outside the current implementation.

## 10. Exception Handling

The implementation includes:

| Exception | HTTP Status |
|---|---:|
| DuplicateSampleCodeException | 409 Conflict |
| SampleNotFoundException | 404 Not Found |
| Invalid business state or status transition | 409 Conflict |
| Authentication failure | 401 Unauthorized |
| Organization access denied | 403 Forbidden |
| Request validation failure | 400 Bad Request |

Existing global exception handling is reused.

## 11. Unit Testing

Test class:

`src/test/java/com/diagnosticlab/sample/service/SampleServiceTest.java`

Six test cases were created:

1. Successful sample creation.
2. Duplicate order test IDs are rejected.
3. Cancelled order item is rejected.
4. Sample type mismatch is rejected.
5. Invalid status transition is rejected.
6. Rejection reason is mandatory.

The focused SampleServiceTest run passed all six tests.

The user also confirmed that the full Maven test suite completed successfully.

## 12. Postman Testing

The following API scenarios were manually verified:

| Scenario | Expected Result | Observed Result |
|---|---:|---:|
| Create sample | 201 | 201 |
| Get sample details | 200 | 200 |
| Get samples by order | 200 | 200 |
| COLLECTED to ACCESSIONED | 200 | 200 |
| ACCESSIONED to IN_PROCESS | 200 | 200 |
| Invalid backward transition | 409 | 409 |
| Reject without reason | 409 | 409 |
| Reject with reason | 200 | 200 |
| Create second sample | 201 | 201 |
| Cancel sample | 200 | 200 |
| Duplicate sample code | 409 | 409 |
| Invalid sample type | 409 | 409 |
| Duplicate order item IDs | 409 | 409 |
| Unauthenticated request | 401 | 401 |
| Cross-organization access | 403 | 403 |
| Sample not found | 404 | 404 |
| Rejected to COLLECTED | 409 | 409 |
| Cancelled to COLLECTED | 409 | 409 |

## 13. Current Scope and Future Improvements

Not included in the current implementation:

- Barcode scanner hardware integration.
- Sample collector identity tracking.
- Detailed sample movement and audit history.
- A dedicated sample rejection timestamp.
- Sample metadata update APIs.
- Result entry and report generation.

These can be considered future improvements.

## 14. Module 3 Progress

Module 3: Test Order & Sample Lifecycle consists of three related parts:

1. Patient Management — completed and merged.
2. Test Order Management — completed and merged.
3. Sample Lifecycle Management — implementation and Postman verification completed; documentation and final PR verification are pending.

All three parts belong to the same Module 3.