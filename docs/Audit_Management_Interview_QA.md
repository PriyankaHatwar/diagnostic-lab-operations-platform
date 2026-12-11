# Audit Management – Interview Questions & Answers

## Important Questions

**Q1. What is Audit Management?**

Audit Management maintains a history of important business activities performed in an application.

**Q2. Why did you implement Audit Management?**

To provide traceability and accountability. Organization administrators can understand who performed an action and when it happened.

**Q3. What information does an audit log store?**

It stores organization ID, actor user ID, action, entity type, entity ID, old values, new values, and creation timestamp.

**Q4. What is the purpose of old_values and new_values?**

They help identify relevant changes by storing previous and updated business values.

**Q5. What is an append-only audit log?**

An append-only audit log allows new records to be inserted but does not provide application APIs to update or delete existing records.

**Q6. How did you integrate audit logging with business modules?**

I injected AuditService into important business services and recorded audit events when important operations were completed.

**Q7. Which operations generate audit events?**

Organization and branch creation or updates, patient creation and status changes, test order creation, sample processing and status changes, result entry, verification and correction, and report release.

**Q8. How do you identify the user performing an action?**

The actor user ID is obtained from the authenticated JWT security context rather than accepting it from the API request.

**Q9. How do you ensure tenant isolation?**

The audit retrieval API checks organization membership and authorization, and audit queries are scoped to the requested organization.

**Q10. Who can access audit logs?**

Authenticated Organization Admin users with valid membership in the requested organization.

## Technical Questions

**Q11. Which database table stores audit records?**

The existing `audit_logs` table in MySQL.

**Q12. Why did you use JSON columns?**

JSON columns provide flexibility for storing relevant old and new business values that can differ across entity types.

**Q13. How does audit logging participate in transactions?**

Audit creation uses the same transaction as the business operation. If that transaction rolls back, the audit record also rolls back.

**Q14. What happens if the business operation fails?**

The transaction rolls back, so its audit record is not committed.

**Q15. How did you implement pagination?**

Using Spring Data JPA `Pageable`, `PageRequest`, and `Page`.

**Q16. Which filters are supported?**

Action, entity type, start date, and end date.

**Q17. How do you validate pagination?**

Page cannot be negative, and page size must be between 1 and 100.

**Q18. How do you validate the date range?**

The controller checks that the start date is not after the end date. Invalid ranges return HTTP 400.

**Q19. Why sort audit records by creation time descending?**

To display the latest business activities first.

**Q20. Why should sensitive patient information not be stored in audit logs?**

Audit logs may be accessed for investigation and traceability. Storing unnecessary sensitive information increases privacy and security risks.

## Scenario-Based Questions

**Q21. What happens if an Organization Admin tries to access another organization's audit logs?**

The organization authorization check prevents access without valid membership and admin permissions.

**Q22. What happens if a user tries to update an audit record through the application API?**

There is no update API exposed by the module.

**Q23. Why is audit logging important in a multi-tenant application?**

It provides organization-level traceability while ensuring one organization cannot access another organization's audit history.

**Q24. What is the difference between application logs and audit logs?**

Application logs help developers troubleshoot technical issues. Audit logs record important business activities for accountability and traceability.

**Q25. Can audit logging fail independently of the business transaction in your implementation?**

No. Audit creation participates in the same transaction. A separate durable audit delivery mechanism is not implemented.

## Advanced Questions

**Q26. What is a limitation of the current audit implementation?**

IP address capture and system actor support are not implemented yet. Audit records also do not have a separate durable delivery mechanism.

**Q27. How would you improve audit logging for a distributed system?**

I would consider a transactional outbox or another durable event publishing mechanism so audit events are not lost between database commits and event processing.

**Q28. How would you protect audit records from database-level modification?**

I would consider restricted database permissions, controlled retention policies, immutable archival storage, and monitoring of privileged database access.

**Q29. How would you support scheduled-job audit events?**

I would introduce a system actor identity so background jobs can generate audit records without a normal authenticated user.

**Q30. What is the business value of this module?**

It improves accountability, traceability, and investigation of important business activities across organizations.

## Interview Summary

I implemented an Audit Management module using Spring Boot, Spring Data JPA, and MySQL.

It records important business activities across organization, branch, patient, test order, sample, result, and report modules. It supports organization-scoped access, JWT-based authorization, pagination, filtering, and input validation.

The implementation uses transactional audit creation and does not expose update or delete APIs for audit records.