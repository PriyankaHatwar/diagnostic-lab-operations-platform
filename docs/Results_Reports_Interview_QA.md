# Results & Reports Module — Interview Questions & Answers

## 1. Important Questions

**Q1. What is the purpose of the Results & Reports module?**

It manages test result entry, verification, correction, report generation, and report release.

**Q2. How is a result associated with an order?**

A result is associated with an individual OrderTest using its orderTestId.

**Q3. Can we enter results before sample processing?**

No. Results can only be entered when the sample status is IN_PROCESS.

**Q4. What happens after result creation?**

The result is stored with ENTERED status and waits for verification.

**Q5. Why is result verification required?**

It ensures that only verified results are included in generated reports.

**Q6. Can a report be generated if one test result is missing?**

No. Every ordered test must have a VERIFIED result.

**Q7. What happens when a report is generated?**

The system creates a DRAFT report and stores snapshots of the verified results.

**Q8. What happens when a report is released?**

Its status changes from DRAFT to RELEASED, and the system records the releasing user and timestamp.

## 2. Essential Technical Questions

**Q9. What is the difference between TestOrder and OrderTest?**

TestOrder represents the complete order. OrderTest represents an individual test inside that order.

**Q10. Why do we maintain a separate result_details table?**

One test result can contain multiple parameters, so we store each parameter separately.

**Q11. Why do we maintain result_history?**

To track result verification and corrections, including old and new result values.

**Q12. How does result correction work?**

Only a VERIFIED result can be corrected. Its status changes to CORRECTED, previous verification details are cleared, and it must be verified again.

**Q13. Why do we store verifiedBy and verifiedAt?**

To identify who verified the result and when verification happened.

**Q14. What is a result snapshot?**

A snapshot is a stored copy of result data at report-generation time.

**Q15. Why are report snapshots important?**

They preserve the result information used in a report, even if the original result changes later.

**Q16. How do you prevent duplicate results?**

We use a unique database constraint on organization_id and order_test_id.

**Q17. How do you prevent cross-organization access?**

We include organizationId in repository queries and validate record ownership.

## 3. Advanced Questions

**Q18. What is report versioning?**

When a new report version is released, the previous RELEASED version becomes SUPERSEDED.

**Q19. Can an already released report be released again?**

No. Only DRAFT reports can be released.

**Q20. What happens if report generation is attempted with incomplete results?**

The API returns HTTP 409 Conflict and identifies the missing or unverified test.

**Q21. Why do we use @Transactional in service methods?**

It ensures related database operations succeed or roll back together.

**Q22. Why do we use DTOs?**

DTOs separate API request and response structures from database entities and support validation.

**Q23. How do you handle result correction history?**

We store the old payload, new payload, correction reason, changed user, and timestamp in result_history.

**Q24. How do you protect report generation from incomplete data?**

The service checks every ordered test and confirms that its result exists and has VERIFIED status before creating the report.

**Q25. What is the purpose of JSON snapshots?**

They allow the system to preserve multiple result parameters in a frozen report payload.

## 4. Scenario-Based Questions

**Q26. What happens if a user tries to enter a result for a COLLECTED sample?**

The request is rejected with HTTP 409 because the sample must be IN_PROCESS.

**Q27. What happens if a verified result needs correction?**

The system changes its status to CORRECTED, stores correction history, clears verification details, and requires re-verification.

**Q28. What happens if a report is generated when CBC is verified but Lipid Profile is not?**

Report generation is rejected because every ordered test must have a VERIFIED result.

**Q29. What happens if another organization requests a report belonging to Organization 9?**

The organization-scoped lookup prevents access to that report.

**Q30. What happens when a new report version is released?**

The new version becomes RELEASED and the previous released version becomes SUPERSEDED.

## 5. Project Explanation for Interview

**Q31. Explain your Results & Reports module.**

I implemented result management and report lifecycle APIs using Spring Boot and Spring Data JPA.

The module supports result creation, verification, correction, and history tracking. Report generation is allowed only when every ordered test has a verified result.

I also implemented report snapshots, report versioning, release management, and organization-level data isolation.

I used transactions, DTO validation, repository-level tenant filtering, and database constraints to maintain data consistency.

## 6. Important HTTP Status Codes

| Status | Meaning |
|---|---|
| 200 | Successful retrieval or update |
| 201 | Result or report created |
| 400 | Invalid request |
| 401 | Unauthorized |
| 403 | Forbidden |
| 404 | Resource not found |
| 409 | Business rule conflict |
