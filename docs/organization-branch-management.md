
# Organization & Branch Management

## 1. Overview

This module manages diagnostic laboratory organizations and their branches.

It supports organization administration, branch management, and organization-level tenant isolation.

The module is implemented within the IAM package of the Diagnostic Lab Operations Platform.

## 2. Business Requirements

The module supports these six user stories:

1. US-ORG-01: Create Organization
2. US-ORG-02: Create Branch
3. US-ORG-03: View Organization and Branch Details
4. US-ORG-04: Update Organization Details
5. US-ORG-05: Update Branch Details and Status
6. US-ORG-06: Enforce Organization-Level Tenant Isolation

## 3. Technology

- Java 21
- Spring Boot 3.5.7
- Spring Web
- Spring Data JPA
- Spring Security
- JWT Authentication
- MySQL 8.4
- Flyway
- Maven
- JUnit 5
- Mockito
- Postman

## 4. API Endpoints

Base path: `/api/v1/organizations`

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/organizations` | Create organization |
| GET | `/api/v1/organizations/{organizationId}` | View organization |
| PUT | `/api/v1/organizations/{organizationId}` | Update organization |
| POST | `/api/v1/organizations/{organizationId}/branches` | Create branch |
| GET | `/api/v1/organizations/{organizationId}/branches` | List branches |
| GET | `/api/v1/organizations/{organizationId}/branches/{branchId}` | View branch |
| PUT | `/api/v1/organizations/{organizationId}/branches/{branchId}` | Update branch |

Protected endpoints require a valid Bearer access token.

## 5. Database Design

Important tables:

- organizations
- branches
- users
- organization_memberships
- roles
- membership_roles
- branch_role_assignments

### Organization

Stores organization details, including:

- Name
- Unique organization code
- Email
- Phone
- Status
- Created and updated timestamps

### Branch

Stores branch details, including:

- Organization reference
- Branch name
- Branch code
- Address
- City and state
- Pincode
- Status
- Created and updated timestamps

### Important Constraints

- Organization code is unique.
- Branch code is unique within an organization.
- Organization membership is unique for an organization-user combination.
- Membership-role assignment prevents duplicate role assignments.
- Foreign keys maintain relationships between organizations, branches, memberships, and roles.

## 6. Tenant Isolation and Authorization

The application uses organization membership to enforce tenant isolation.

Authorization flow:

1. Extract the authenticated user ID from the JWT subject.
2. Find the user's ACTIVE membership in the requested organization.
3. Verify that the membership has the ORGANIZATION_ADMIN role.
4. Allow the organization operation only after authorization succeeds.

Branch operations also use organization-scoped repository methods.

This prevents a user from accessing another organization's branches by changing the organization ID or branch ID in an API request.

## 7. JWT Account Status Validation

An additional security improvement was implemented during the final review.

The JWT decoder now checks the current user account status in the database during token validation.

Expected behavior:

- ACTIVE account: JWT authentication allowed.
- INACTIVE account: JWT authentication rejected.
- SUSPENDED account: JWT authentication rejected.
- Invalid user ID: JWT authentication rejected.

This ensures that suspending an account blocks its previously issued access token on the next protected API request.

## 8. Exception Handling and Validation

The module handles:

- Unauthorized requests
- Organization access denied
- Organization not found
- Duplicate branch code
- Invalid request fields
- Missing branch records

Important HTTP responses:

| Scenario | HTTP Status |
|---|---:|
| Successful retrieval or update | 200 |
| Successful creation | 201 |
| Invalid request data | 400 |
| Unauthenticated request | 401 |
| Unauthorized organization access | 403 |
| Resource not found | 404 |
| Duplicate branch code | 409 |

## 9. Testing and Verification

### Automated Tests

- OrganizationServiceTest: 15 tests passed.
- BranchServiceTest: 15 tests passed.
- `mvn clean verify`: BUILD SUCCESS after the JWT account-status validation change.

### API Verification with Postman

Verified scenarios include:

- Organization creation and retrieval.
- Organization update.
- Branch creation.
- Branch listing and retrieval.
- Branch update and deactivation.
- Duplicate branch code rejection.
- Invalid organization and branch request data.
- Unauthorized requests.
- Cross-organization access rejection.
- Nonexistent branch retrieval.

### JWT Account Status Verification

The following runtime test was performed:

| Test scenario | Actual result |
|---|---|
| ACTIVE user with valid JWT | 200 OK |
| SUSPENDED user with previously issued JWT | 401 Unauthorized |
| User status restored to ACTIVE | Database confirmed ACTIVE |

The test account was restored to ACTIVE after verification.

## 10. Implementation Structure

Main package:

`com.diagnosticlab.iam`

Important classes include:

- OrganizationController
- OrganizationService
- BranchService
- Organization
- Branch
- User
- BranchRepository
- UserRepository
- SecurityConfig

DTOs and exception classes support request validation and API responses.

## 11. Security and Engineering Considerations

- Passwords are stored using BCrypt hashing.
- JWTs are signed using HS256.
- JWT issuer and expiry are validated.
- The application uses stateless security.
- Organization membership and roles control tenant access.
- Database constraints protect relational integrity.
- JWT validation now checks current account status.

### Future Improvements

- Evaluate caching or other approaches if the per-request database status check becomes a performance bottleneck.
- Add dedicated automated tests for JWT account-status validation.
- Add broader integration tests for authorization and tenant isolation.
- Review database failure handling during JWT validation.
- Complete production-readiness and deployment reviews.

## 12. Completion Status

The core Organization & Branch Management functionality has been implemented and verified through automated tests and Postman.

Final module closure still requires documentation review, GitHub work tracking, code review, and interview preparation.
