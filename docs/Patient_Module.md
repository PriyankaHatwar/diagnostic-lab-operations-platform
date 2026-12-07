# Patient Module — Implementation Documentation

## 1. Module Overview

The Patient Module is part of the Diagnostic Lab Operations Platform.

Its responsibility is to maintain patient information within an organization.

A diagnostic laboratory needs patient information before creating test orders. Therefore, patient registration and patient record management are important steps in the laboratory workflow.

The module currently supports:

- Patient registration.
- Retrieving a patient by ID.
- Listing patients belonging to an organization.
- Updating patient information.
- Activating and deactivating patient records.
- Duplicate patient code validation.
- Request data validation.
- Organization-level access control.
- Tenant isolation.

## 2. Business Purpose — What and Why

### What did we build?

We implemented REST APIs that allow an authorized Organization Admin to register, retrieve, list, update, activate, and deactivate patient records.

### Why did we build it?

- A laboratory needs patient information before creating test orders.
- Each patient must belong to an organization.
- Patient codes must be unique within an organization.
- One organization must not access another organization's patient records.
- Invalid patient information must be rejected.
- Patient records may need to be deactivated without permanently deleting historical information.

The module supports organization-level data isolation.

## 3. Database Design

The module uses the existing `patients` table created through the Flyway V1 migration.

No duplicate table or additional migration was required for the implemented patient operations.

Important columns:

| Column | Purpose |
|---|---|
| id | Primary key |
| organization_id | Owner organization |
| patient_code | Organization-specific patient code |
| first_name | Patient first name |
| last_name | Patient last name |
| date_of_birth | Date of birth |
| gender | Gender |
| phone | Contact number |
| email | Email address |
| address | Address |
| status | ACTIVE or INACTIVE |
| created_at | Creation timestamp |
| updated_at | Last update timestamp |

### Database constraints

- Patient code is unique within an organization.
- Organization ID references the organizations table.
- Organization deletion is restricted when dependent patient records exist.
- Patient status is restricted to ACTIVE or INACTIVE.

The database schema is reused rather than creating a duplicate table.

## 4. Entity Layer

File:

`src/main/java/com/diagnosticlab/patient/domain/Patient.java`

### Responsibility

The Patient entity maps the Java object to the `patients` database table.

It contains:

- JPA entity mapping.
- Primary key configuration.
- Column mappings.
- Unique constraints.
- Creation and update timestamp callbacks.
- Patient status.

### Important implementation details

- `@Entity` maps the class to a database entity.
- `@Table` defines the table and unique constraints.
- `@Id` identifies the primary key.
- `@GeneratedValue` uses database identity generation.
- `@Column` maps Java fields to database columns.
- `@PrePersist` initializes timestamps before insertion.
- `@PreUpdate` updates the timestamp before an entity update.

The entity uses a public no-argument constructor for JPA and application instantiation.

## 5. Repository Layer

File:

`src/main/java/com/diagnosticlab/patient/repository/PatientRepository.java`

The repository extends `JpaRepository<Patient, Long>`.

Implemented methods:

### existsByOrganizationIdAndPatientCode()

Checks whether a patient code already exists within an organization.

This prevents duplicate patient codes in the same organization.

### findByIdAndOrganizationId()

Retrieves a patient using both patient ID and organization ID.

This ensures that a patient is retrieved only within the requested organization.

### findAllByOrganizationId()

Retrieves all patients belonging to the specified organization.

This prevents unrestricted global patient listing.

## 6. DTO Layer

### CreatePatientRequest

File:

`src/main/java/com/diagnosticlab/patient/dto/CreatePatientRequest.java`

Represents the incoming patient registration request.

Validation includes:

- `@NotBlank` for patient code and first name.
- `@Size` for maximum field lengths.
- `@Past` for date of birth.
- `@Email` for email format.

### UpdatePatientRequest

File:

`src/main/java/com/diagnosticlab/patient/dto/UpdatePatientRequest.java`

Represents the request for updating patient details.

It supports updating:

- First name.
- Last name.
- Date of birth.
- Gender.
- Phone.
- Email.
- Address.

Validation includes:

- `@NotBlank` for first name.
- `@Size` for maximum field lengths.
- `@Past` for date of birth.
- `@Email` for email format.

Patient code is not part of this request and remains unchanged during patient updates.

### ChangePatientStatusRequest

File:

`src/main/java/com/diagnosticlab/patient/dto/ChangePatientStatusRequest.java`

Represents a patient status change request.

The accepted status values are:

- `ACTIVE`
- `INACTIVE`

Validation uses `@NotBlank` and `@Pattern` to restrict the accepted values.

### PatientResponse

File:

`src/main/java/com/diagnosticlab/patient/dto/PatientResponse.java`

Represents the patient information returned by the APIs.

It includes patient ID, organization ID, patient details, status, and timestamps.

### Why DTOs?

DTOs separate API request and response structures from database entities.

They also allow request validation and prevent direct exposure of entity objects through controller methods.

## 7. Service Layer

File:

`src/main/java/com/diagnosticlab/patient/service/PatientService.java`

The service layer contains the patient business logic.

It uses:

- PatientRepository
- OrganizationService

### createPatient()

Implementation flow:

1. Verify Organization Admin authorization.
2. Check whether the patient code already exists in the organization.
3. Throw DuplicatePatientCodeException if the code already exists.
4. Create a Patient entity.
5. Set the organization ID and patient information.
6. Save the entity through the repository.
7. Convert the saved entity into PatientResponse.
8. Return the response.

The method uses transaction management.

### getPatient()

Implementation flow:

1. Verify Organization Admin authorization.
2. Search using patient ID and organization ID.
3. Throw PatientNotFoundException if no matching record exists.
4. Convert the entity into PatientResponse.
5. Return the response.

The method uses read-only transaction management.

### getPatients()

Implementation flow:

1. Verify Organization Admin authorization.
2. Retrieve patients using organization ID.
3. Convert each entity into PatientResponse.
4. Return the list.

The method uses read-only transaction management.

### updatePatient()

Implementation flow:

1. Verify Organization Admin authorization.
2. Find the patient using patient ID and organization ID.
3. Throw PatientNotFoundException if the patient does not exist.
4. Update the permitted patient details.
5. Save the updated patient.
6. Convert the saved entity into PatientResponse.
7. Return the response.

Patient code and organization ownership are not changed by this operation.

### updatePatientStatus()

Implementation flow:

1. Verify Organization Admin authorization.
2. Find the patient using patient ID and organization ID.
3. Throw PatientNotFoundException if the patient does not exist.
4. Set the requested status to ACTIVE or INACTIVE.
5. Save the updated patient.
6. Convert the saved entity into PatientResponse.
7. Return the response.

This operation supports both deactivation and reactivation.

### mapToResponse()

This private method converts Patient entity objects into PatientResponse DTOs.

It avoids repeating mapping logic in different service methods.

## 8. Controller Layer

File:

`src/main/java/com/diagnosticlab/patient/controller/PatientController.java`

The controller exposes REST endpoints.

Base URL:

`/api/v1/organizations/{organizationId}/patients`

### Implemented endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/organizations/{organizationId}/patients` | Create patient |
| GET | `/api/v1/organizations/{organizationId}/patients/{patientId}` | Get patient by ID |
| GET | `/api/v1/organizations/{organizationId}/patients` | Get all patients |
| PUT | `/api/v1/organizations/{organizationId}/patients/{patientId}` | Update patient details |
| PATCH | `/api/v1/organizations/{organizationId}/patients/{patientId}/status` | Activate or deactivate patient |

### Important annotations

- `@RestController` identifies the REST controller.
- `@RequestMapping` defines the common API path.
- `@PostMapping` handles patient creation.
- `@GetMapping` handles retrieval.
- `@PutMapping` handles patient detail updates.
- `@PatchMapping` handles patient status changes.
- `@PathVariable` reads IDs from the URL.
- `@RequestBody` reads JSON request data.
- `@Valid` triggers DTO validation.
- `@ResponseStatus(HttpStatus.CREATED)` returns HTTP 201 for successful patient creation.

## 9. Exception Handling

File:

`src/main/java/com/diagnosticlab/common/exception/GlobalExceptionHandler.java`

Patient-specific exceptions:

### DuplicatePatientCodeException

Returned as HTTP 409 Conflict.

Used when the patient code already exists within the organization.

### PatientNotFoundException

Returned as HTTP 404 Not Found.

Used when the requested patient does not exist within the specified organization.

Existing global exception handlers are preserved.

Request validation errors return HTTP 400 Bad Request.

Organization access failures return HTTP 403 Forbidden.

Missing or invalid authentication returns HTTP 401 Unauthorized.

## 10. Authorization and Tenant Isolation

The Patient Service uses:

`OrganizationService.verifyOrganizationAdmin(organizationId)`

This existing method verifies that the authenticated user has an active Organization Admin membership for the requested organization.

It is called before patient creation, retrieval, listing, updating, and status changes.

### Why is this important?

This is a multi-tenant application.

Patient records belong to individual organizations. One organization's users must not be allowed to access another organization's records.

We also use organization ID in repository queries, rather than retrieving patients using patient ID alone.

### Verified scenarios

- Organization 9 admin accessed Organization 9 patient successfully.
- The same user attempted to access Organization 8 and received HTTP 403.
- A request without an access token received HTTP 401.
- Patient update and status operations returned successful responses for the authorized organization.

**Current authorization scope:** Patient operations are restricted to Organization Admin users. Other laboratory roles have not yet been enabled for these operations.

## 11. Unit Testing

Test file:

`src/test/java/com/diagnosticlab/patient/service/PatientServiceTest.java`

JUnit 5 and Mockito are used.

Nine unit tests are implemented:

| Test | Expected behavior |
|---|---|
| shouldCreatePatientSuccessfully | Patient is created |
| shouldThrowExceptionWhenPatientCodeAlreadyExists | Duplicate code exception |
| shouldGetPatientSuccessfully | Patient is retrieved |
| shouldThrowExceptionWhenPatientDoesNotExist | Patient not found exception |
| shouldGetAllPatientsForOrganization | Organization-scoped patient list |
| shouldUpdatePatientSuccessfully | Patient details are updated |
| shouldThrowExceptionWhenUpdatingNonExistingPatient | Update fails for missing patient |
| shouldDeactivatePatientSuccessfully | Patient status becomes INACTIVE |
| shouldReactivatePatientSuccessfully | Patient status becomes ACTIVE |

### Verified test result

The complete Maven test suite was executed using:

`mvn clean test`

Result:

- Total tests: 66
- Failures: 0
- Errors: 0
- Skipped: 0
- Build status: BUILD SUCCESS

PatientServiceTest result:

- Tests run: 9
- Failures: 0
- Errors: 0
- Skipped: 0

## 12. Postman API Testing

The following scenarios were manually verified.

| Scenario | Actual result |
|---|---|
| Create patient | 201 Created |
| Get patient by ID | 200 OK |
| Get all patients | 200 OK |
| Duplicate patient code | 409 Conflict |
| Invalid patient data | 400 Bad Request |
| Patient not found | 404 Not Found |
| Cross-organization access | 403 Forbidden |
| Missing access token | 401 Unauthorized |
| Update patient details | 200 OK |
| Deactivate patient | 200 OK |
| Verify inactive status through GET | 200 OK; status INACTIVE |
| Reactivate patient | 200 OK |
| Verify active status through GET | 200 OK; status ACTIVE |

The above scenarios were manually verified during development.

## 13. Current Implementation Scope

### Implemented

- Patient registration.
- Patient retrieval by ID.
- Organization-scoped patient listing.
- Patient detail updates.
- Patient activation and deactivation.
- Duplicate patient code validation.
- Request validation.
- Organization Admin authorization.
- Tenant isolation.
- Centralized exception handling.
- Unit tests.
- Postman API verification.

### Not implemented yet / Future improvements

- Permanent patient record deletion.
- Pagination and filtering.
- Broader role-based permissions for laboratory staff.
- Additional patient-data audit capabilities, where required.

### Patient deactivation decision

Patient records are deactivated using the INACTIVE status rather than permanently deleted.

This preserves the patient record for historical relationships with test orders and reports.

A future Test Order Management implementation must enforce the business rule that new test orders cannot be created for inactive patients.

## 14. Important Technical Decisions

1. Reused the existing Flyway database schema.
2. Used Spring Data JPA for repository operations.
3. Used DTO records to separate API data from entities.
4. Used Jakarta Bean Validation for request validation.
5. Used service-layer authorization through OrganizationService.
6. Included organization ID in patient retrieval queries.
7. Used centralized exception handling.
8. Used JUnit 5 and Mockito for unit testing.
9. Used status-based deactivation instead of permanent deletion.
10. Kept patient code immutable during patient detail updates.

## 15. Module Completion Summary

Patient Management implementation supports patient registration, retrieval, listing, detail updates, deactivation, and reactivation.

The implementation is integrated with the existing organization authorization mechanism and organization-level data isolation.

Nine PatientServiceTest cases passed, and the complete Maven test suite passed with 66 tests and zero failures or errors.

Postman verification covered successful operations, validation, duplicate patient codes, authentication, authorization, and patient status changes.

The next business workflow step is Test Order Creation, which will use patient information as part of the order lifecycle.