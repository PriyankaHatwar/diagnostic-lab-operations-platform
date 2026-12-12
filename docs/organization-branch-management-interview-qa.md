# Organization & Branch Management – Interview Questions and Answers

## 1. Module Overview

**Q1. What is the purpose of the Organization & Branch Management module?**

This module manages diagnostic laboratory organizations and their branches. It allows authorized users to create, view, and update organization and branch details while maintaining organization-level tenant isolation.

**Q2. Why does a diagnostic lab system need organization and branch management?**

A diagnostic lab chain may operate multiple branches under one organization. The system must manage these branches centrally while ensuring that users can access only the organizations for which they have permission.

**Q3. What architecture did you use?**

I used a modular monolithic architecture with Spring Boot. The application has separate packages for controllers, services, repositories, domain entities, and DTOs.

## 2. Multi-Tenancy and Security

**Q4. What is multi-tenancy?**

Multi-tenancy is an architecture in which one application serves multiple organizations while keeping their data isolated.

In this project, organizations share the same application and database, but organization-level authorization controls access to their data.

**Q5. How did you implement tenant isolation?**

I implemented organization-level access validation.

The authorization flow is:

1. Extract the authenticated user ID from the JWT.
2. Find the user's ACTIVE membership in the requested organization.
3. Verify that the membership has the ORGANIZATION_ADMIN role.
4. Allow the operation only after successful validation.

Otherwise, the request is rejected.

**Q6. Why do you check organization membership instead of only checking the user's role?**

A role alone does not establish which organization the user belongs to. A user may have administrative permissions in one organization but no access to another.

Therefore, authorization must consider both organization membership and assigned role.

**Q7. What happens when a user tries to access another organization's branch?**

The service first verifies access to the requested organization. If the user does not have an active membership with the required role, the request is rejected with HTTP 403.

**Q8. What is the difference between authentication and authorization?**

Authentication verifies who the user is. Authorization verifies what the authenticated user is allowed to do.

In this project, JWT-based authentication identifies the user, while organization membership and role checks authorize organization operations.

**Q9. How does the application reject an old JWT after a user account is suspended?**

The JWT decoder uses a custom account-status validator. During token validation, it checks whether the user currently has ACTIVE status in the database.

If the account is suspended or inactive, the token is rejected with HTTP 401, even if its expiry time has not been reached.

**Q10. What is the trade-off of checking account status from the database for every JWT validation?**

It provides current account-status validation, but introduces a database query during token validation.

For a larger system, caching with appropriate invalidation could reduce database load while preserving security requirements.

## 3. Database Design

**Q11. Which database tables support this module?**

The main tables are:

- organizations
- branches
- users
- organization_memberships
- roles
- membership_roles
- branch_role_assignments

**Q12. How are organizations and branches related?**

One organization can have multiple branches. Each branch belongs to one organization through the organization_id foreign key.

This represents a one-to-many relationship.

**Q13. Why is the branch code unique within an organization instead of globally unique?**

Different organizations may use the same branch code. For example, two organizations can both have a branch named or coded MAIN.

Therefore, the database enforces a composite unique constraint on organization_id and code.

**Q14. Why do you use foreign keys and unique constraints?**

Foreign keys maintain referential integrity between related records. Unique constraints prevent duplicate business records, even when concurrent requests reach the database.

**Q15. Why do you use organization-scoped repository methods?**

Methods such as `findByIdAndOrganization_Id` ensure that branch lookup is restricted to the requested organization.

This adds a database-level scope to the service's authorization checks and reduces the risk of cross-tenant data access.

## 4. Spring Boot Implementation

**Q16. What is the responsibility of the Controller layer?**

The controller exposes REST endpoints, receives HTTP requests, validates request DTOs, and returns HTTP responses.

Business rules are handled in the service layer.

**Q17. What is the responsibility of the Service layer?**

The service layer implements business logic, including:

- Organization and branch creation.
- Organization and branch updates.
- Duplicate code validation.
- Membership and role verification.
- Organization-scoped branch retrieval.

**Q18. Why do you use DTOs instead of exposing JPA entities directly?**

DTOs control which fields are accepted and returned through APIs. They also prevent exposing internal entity relationships and database implementation details.

**Q19. Why do you use Bean Validation?**

Bean Validation checks incoming request data before business logic executes.

For example, organization names cannot be blank, branch codes must follow the accepted pattern, and pincodes must contain six digits.

**Q20. How do you handle duplicate branch codes?**

The service checks whether the branch code already exists within the organization. If it does, a DuplicateBranchCodeException is thrown and the global exception handler returns HTTP 409 Conflict.

During branch updates, the duplicate check excludes the current branch ID.

**Q21. Why do you use a GlobalExceptionHandler?**

It centralizes exception handling and provides consistent HTTP responses instead of repeating error-handling code in every controller.

## 5. REST APIs

**Q22. Which endpoints did you implement?**

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/organizations` | Create organization |
| GET | `/api/v1/organizations/{organizationId}` | View organization |
| PUT | `/api/v1/organizations/{organizationId}` | Update organization |
| POST | `/api/v1/organizations/{organizationId}/branches` | Create branch |
| GET | `/api/v1/organizations/{organizationId}/branches` | List branches |
| GET | `/api/v1/organizations/{organizationId}/branches/{branchId}` | View branch |
| PUT | `/api/v1/organizations/{organizationId}/branches/{branchId}` | Update branch |

**Q23. Which HTTP status codes did you use?**

- 200 OK – Successful retrieval or update.
- 201 Created – Successful creation.
- 400 Bad Request – Invalid request data.
- 401 Unauthorized – Missing or invalid authentication.
- 403 Forbidden – Insufficient organization access.
- 404 Not Found – Requested resource does not exist.
- 409 Conflict – Duplicate business data.

## 6. Testing and Verification

**Q24. How did you test the service layer?**

I used JUnit 5 and Mockito.

The OrganizationServiceTest class contains 15 tests, and BranchServiceTest contains 15 tests. Both test classes passed.

**Q25. What scenarios did you verify using Postman?**

I verified successful creation and retrieval, organization and branch updates, duplicate branch codes, invalid request data, missing authentication, cross-organization access, and nonexistent branch retrieval.

**Q26. How did you verify tenant isolation?**

I used an authenticated user associated with one organization and attempted to access another organization.

The application rejected the cross-organization request with HTTP 403.

**Q27. How did you verify JWT account-status validation?**

I verified that an ACTIVE user could access a protected endpoint and received HTTP 200.

After changing the user's status to SUSPENDED, the same existing JWT was rejected with HTTP 401. I restored the account status to ACTIVE afterward.

**Q28. Did you run Maven verification?**

Yes. I ran `mvn clean verify`, and Maven reported BUILD SUCCESS after the JWT account-status validation change.

This verifies the configured Maven build and tests, not every possible production scenario.

## 7. Practical Design Questions

**Q29. What happens if two requests try to create branches with the same code simultaneously?**

An application-level duplicate check provides an early validation response. However, two concurrent requests could both pass that check.

The database unique constraint is the final protection against duplicate records. The resulting database constraint violation should be translated into a suitable HTTP 409 response.

**Q30. How would you improve this module for production?**

Possible improvements include:

- Automated integration tests using Testcontainers.
- Dedicated automated JWT account-status validation tests.
- Better handling of concurrent duplicate requests.
- Performance monitoring and caching where appropriate.
- More granular branch-level permissions.
- Audit logging for organization and branch changes.

**Q31. Why did you use a modular monolith instead of microservices?**

The project initially has a manageable scope and benefits from simpler deployment, transactions, and development.

A modular monolith keeps business boundaries organized without introducing the operational complexity of distributed services prematurely.

## 8. Honest Project Experience

**Q32. Did you implement every production improvement?**

No. The core organization and branch functionality, tenant isolation, service tests, and API verification are implemented. Some production improvements, such as comprehensive integration testing and caching, remain future work.

**Q33. Was this module reviewed through a team-based Pull Request process?**

I created a feature branch, committed and pushed the implementation, and merged Pull Request #9 into main. This was a solo-developed project, so independent peer review was not performed.

**Q34. What was your biggest learning from this module?**

My biggest learning was that tenant isolation must be enforced at the service and data-access levels. Authentication alone is not enough. Every organization-specific operation must verify the user's active membership and permissions.

---

## Final Interview Preparation

Before the interview, make sure you can explain these five topics without reading:

1. Organization-level tenant isolation.
2. JWT authentication and account-status validation.
3. Organization, membership, role, and branch database relationships.
4. Service-layer business logic and exception handling.
5. Unit testing, Postman verification, and production improvements.

**Important:** Explain only what you implemented and verified. Clearly distinguish completed functionality from future improvements.