# Reporting & Analytics Module — Interview Questions and Answers

## Important Questions

### 1. What is the purpose of the Reporting & Analytics module?
It provides organization-level operational insights such as total orders, revenue, samples, released reports, and branch-wise performance.

### 2. Which APIs did you implement?
I implemented five GET APIs:
- Dashboard Summary
- Order Analytics
- Sample Analytics
- Report Analytics
- Branch Analytics

### 3. Which technologies did you use?
Spring Boot, Spring Data JPA, JPQL aggregate queries, DTOs, MySQL, and Spring Security.

### 4. How did you calculate total revenue?
I used the SQL aggregate function SUM on the existing test-order total amount. COALESCE returns zero when there are no matching records.

### 5. What is the purpose of COALESCE?
COALESCE handles NULL values. It ensures that the revenue result is zero instead of NULL when no orders match the filter.

### 6. Why did you use aggregate queries?
Aggregate queries calculate counts and sums directly in the database. This avoids loading all records into Java and improves efficiency.

### 7. What is the purpose of DTOs?
DTOs define the response structure and expose only the analytics data required by the API.

### 8. How does date filtering work?
The APIs accept optional startDate and endDate parameters. The repository filters records using the relevant date field.

### 9. Which date fields are used?
- Orders and revenue: orderDate
- Samples: collectedAt
- Released reports: releasedAt
- Report status breakdown: createdAt

### 10. How do you validate the date range?
The service checks whether startDate is after endDate. If so, it returns HTTP 400 Bad Request.

### 11. How did you implement branch-wise analytics?
I grouped order and sample aggregates by branch and combined the results using a map keyed by branch ID.

### 12. Why did you use separate aggregate queries?
Joining multiple one-to-many relationships can multiply rows and produce incorrect counts or revenue. Separate aggregate queries avoid this problem.

## Security Questions

### 13. How is organization-level access controlled?
The service calls the existing OrganizationAuthorizationService to verify that the requester has Organization Admin access.

### 14. How do you prevent cross-organization data access?
Every analytics query filters by organization ID, and authorization is checked before returning the data.

### 15. Why is authorization important in a multi-tenant application?
It prevents users from accessing another organization's business data.

## Technical Questions

### 16. Why are these APIs GET requests?
They only retrieve analytics data and do not modify application records.

### 17. Why did you use read-only transactions?
Analytics operations only read data. Read-only transactions clearly express this intent and can help the persistence layer optimize read operations.

### 18. What is JPQL?
JPQL is Java Persistence Query Language. It queries entity objects and their fields instead of directly querying database tables.

### 19. What is the difference between COUNT and SUM?
COUNT returns the number of matching records. SUM adds the values of a numeric field.

### 20. What happens when no records match?
Count queries return zero, and revenue uses COALESCE to return zero instead of NULL.

### 21. Did you create a new database migration?
No. The module uses existing tables and relationships, so no new migration was required.

### 22. How did you test the APIs?
I ran Maven tests and validated all five GET endpoints using Postman with a valid Organization Admin token.

### 23. What HTTP response did you receive for a valid request?
HTTP 200 OK.

### 24. What happens when the date range is invalid?
The API returns HTTP 400 Bad Request.

## Scenario-Based Questions

### 25. Why might branch analytics not show every branch?
The current implementation returns branches that have relevant orders or samples in the selected period. Branches without matching activity are not included.

### 26. How would you improve analytics performance for large datasets?
I would review query execution plans, add appropriate indexes, monitor query performance, and consider caching frequently requested summaries.

### 27. How would you support CSV or PDF exports?
I would add export endpoints that reuse the analytics service and generate files in the requested format.

### 28. What are the limitations of the current module?
It provides basic operational analytics. Advanced trends, exports, caching, and scheduled reports are future enhancements.

## Short Project Explanation

I implemented the Reporting & Analytics module in our Diagnostic Lab Operations Platform. It provides five organization-level APIs for dashboard summary, order analytics, sample analytics, report analytics, and branch-wise analytics. I used Spring Boot, Spring Data JPA, JPQL aggregate queries, DTOs, and existing organization authorization. I also implemented optional date filters and validated the APIs using Postman and Maven tests.
