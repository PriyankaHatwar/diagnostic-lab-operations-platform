
# Diagnostic Test Catalog

## 1. Overview

The Diagnostic Test Catalog manages the diagnostic tests offered by each organization in the Diagnostic Lab Operations Platform.

Each organization maintains its own catalog. Organization administrators can create, retrieve, list, update, activate, and deactivate diagnostic tests.

This is part of the platform's Catalog functionality and integrates with Test Order Management.

## 2. Business Purpose

Diagnostic labs offer different tests with different prices, sample types, and turnaround times.

The catalog provides a centralized place to maintain these details.

When an organization administrator creates a test order, the Test Order module retrieves the selected diagnostic test from the organization's catalog.

## 3. Implemented Functionality

- Create a diagnostic test.
- Retrieve a diagnostic test by ID.
- List diagnostic tests belonging to an organization.
- Update diagnostic test details.
- Activate a diagnostic test.
- Deactivate a diagnostic test.
- Prevent duplicate test codes within the same organization.
- Enforce organization-level access and data isolation.

Test codes are not changed through the update operation.

## 4. Package Structure

Base package:

`com.diagnosticlab.catalog`

Implemented packages and classes:

### Domain
- `DiagnosticTest.java`

### Repository
- `DiagnosticTestRepository.java`

### DTO
- `CreateDiagnosticTestRequest.java`
- `UpdateDiagnosticTestRequest.java`
- `ChangeDiagnosticTestStatusRequest.java`
- `DiagnosticTestResponse.java`

### Service
- `DiagnosticTestService.java`

### Controller
- `DiagnosticTestController.java`

Related common exception handling:
- `DuplicateDiagnosticTestCodeException.java`
- Existing `DiagnosticTestNotFoundException.java`
- `GlobalExceptionHandler.java`

## 5. Database Design

The implementation reuses the existing `tests` table created by the initial database migration.

No new database migration was required.

Important columns:

| Column | Purpose |
|---|---|
| id | Primary key |
| organization_id | Owning organization |
| test_code | Organization-specific test code |
| test_name | Diagnostic test name |
| description | Test description |
| price | Test price |
| sample_type | Required sample type |
| turnaround_time_hours | Expected turnaround time |
| status | ACTIVE or INACTIVE |
| created_at | Creation timestamp |
| updated_at | Last update timestamp |

Database constraints include:

- Unique test code within an organization.
- Organization and test ID composite uniqueness.
- Foreign key to the organization.
- Non-negative price.
- Positive turnaround time.
- Status restricted to ACTIVE or INACTIVE.

## 6. API Endpoints

Base URL:

`/api/v1/organizations/{organizationId}/tests`

| Operation | Method | Endpoint |
|---|---|---|
| Create test | POST | `/api/v1/organizations/{organizationId}/tests` |
| Get test by ID | GET | `/api/v1/organizations/{organizationId}/tests/{testId}` |
| List tests | GET | `/api/v1/organizations/{organizationId}/tests` |
| Update test | PUT | `/api/v1/organizations/{organizationId}/tests/{testId}` |
| Change status | PATCH | `/api/v1/organizations/{organizationId}/tests/{testId}/status` |

All endpoints require authentication.

## 7. Validation Rules

Create and update requests use Jakarta Bean Validation.

Implemented validations include:

- Test code is required and limited to 50 characters.
- Test name is required and limited to 150 characters.
- Description is limited to 500 characters.
- Price is required and cannot be negative.
- Sample type is required and limited to 50 characters.
- Turnaround time is required and must be positive.
- Status must be ACTIVE or INACTIVE.

Duplicate test codes within the same organization are rejected.

The database unique constraint also protects against duplicate values during concurrent requests.

## 8. Security and Tenant Isolation

The service uses the existing `OrganizationService.verifyOrganizationAdmin()` authorization method.

This verifies that the authenticated user has an active organization membership with the ORGANIZATION_ADMIN role.

Repository operations use organization-scoped queries:

- `findByIdAndOrganizationId()`
- `findAllByOrganizationId()`
- `existsByOrganizationIdAndTestCode()`

This prevents users from retrieving or modifying diagnostic tests belonging to another organization through these service operations.

## 9. Test Order Integration

The Test Order module uses the Diagnostic Test Catalog.

During test order creation:

1. The service retrieves the selected diagnostic test using its ID and organization ID.
2. It checks that the diagnostic test exists.
3. It checks that the diagnostic test is ACTIVE.
4. It reads the current catalog price.
5. It stores the test name and unit price as order-item snapshots.
6. It calculates the order-item subtotal and total.

The snapshot preserves the test name and price used when the order was created.

Later catalog price or name changes do not automatically change existing order-item snapshots.

Inactive diagnostic tests cannot be selected for new orders through the existing order creation logic.

## 10. Unit Testing

`DiagnosticTestServiceTest.java` uses JUnit 5 and Mockito.

The tests cover:

- Successful diagnostic test creation.
- Duplicate test code rejection.
- Successful retrieval.
- Diagnostic test not-found handling.
- Organization-specific listing.
- Successful test detail update.
- Successful status change.

The full project Maven test suite completed successfully after adding Catalog tests.

## 11. Postman Verification

The following scenarios were manually verified:

| Scenario | Expected / Actual HTTP Status |
|---|---:|
| Create diagnostic test successfully | 201 |
| Duplicate test code | 409 |
| Get diagnostic test by ID | 200 |
| List diagnostic tests | 200 |
| Update diagnostic test | 200 |
| Deactivate diagnostic test | 200 |
| Reactivate diagnostic test | 200 |
| Get non-existing diagnostic test | 404 |
| Access test through another organization | 404 |
| Access without authentication | 401 |
| Invalid request data | 400 |

## 12. HTTP Exception Handling

The implementation uses the existing global exception handling mechanism.

Important responses:

- `201 Created` — diagnostic test created.
- `200 OK` — successful retrieval, listing, update, or status change.
- `400 Bad Request` — request validation failure.
- `401 Unauthorized` — missing or invalid authentication.
- `404 Not Found` — diagnostic test not found within the requested organization.
- `409 Conflict` — duplicate diagnostic test code.

## 13. Current Scope and Future Improvements

The following are not claimed as implemented:

- Pagination and sorting for catalog listing.
- Advanced catalog search and filtering.
- Audit history for catalog changes.
- Bulk import and export.
- More detailed catalog permission roles.

These can be considered future improvements.

## 14. Summary

The Diagnostic Test Catalog provides organization-scoped management of diagnostic tests.

It supports test creation, retrieval, listing, updates, and status management. It also integrates with Test Order Management, which uses catalog information and stores order-time snapshots of test names and prices.

The implementation reuses the existing database schema and organization authorization mechanism.
