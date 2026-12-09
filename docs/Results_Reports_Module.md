# Results & Reports Module

## 1. Business Story

After a diagnostic lab collects and processes a patient's sample, laboratory staff need to enter test results.

A result must be verified before it can be included in a diagnostic report.

The system allows authorized organization administrators to create results, verify them, track corrections, generate reports, and release reports.

The module supports multiple diagnostic organizations while keeping their data isolated.

## 2. WHY — Why Do We Need This Module?

- To store test results against individual ordered tests.
- To ensure results are verified before report generation.
- To maintain a history of result verification and corrections.
- To prevent incomplete reports.
- To preserve result data as it existed when a report was generated.
- To control report release and versioning.
- To prevent cross-organization data access.

## 3. WHAT — What Did We Implement?

### Result Management

- Create results for ordered tests.
- Store result parameters such as parameter name, value, unit, reference range, and flag.
- Validate sample status before accepting results.
- Maintain one result per ordered test.
- Retrieve result details.

### Result Verification

- Allow verification of entered results.
- Store the verifying user's ID and verification timestamp.
- Allow corrected results to be verified again.

### Result Correction and History

- Allow correction only after a result has been verified.
- Change the result status to CORRECTED.
- Clear previous verification metadata.
- Store old and new result payloads with a correction reason and user details.
- Require re-verification after correction.

### Report Management

- Generate reports only when every ordered test has a VERIFIED result.
- Create report versions.
- Store result snapshots in the report.
- Release draft reports.
- Mark the previous released report as SUPERSEDED when a newer version is released.
- Retrieve individual reports and report versions.

### Tenant Isolation

- Scope result and report queries by organization ID.
- Validate organization ownership before accessing records.

## 4. HOW — How Does the Workflow Work?

1. A sample reaches IN_PROCESS status.
2. The authorized user enters results for an ordered test.
3. The result is stored with status ENTERED.
4. The authorized user verifies the result.
5. The result status becomes VERIFIED.
6. If a correction is required, the result becomes CORRECTED and must be verified again.
7. Once every ordered test has a VERIFIED result, the system allows report generation.
8. The system creates a DRAFT report and saves result snapshots.
9. The authorized user releases the report.
10. The report status becomes RELEASED.

## 5. Result Status Lifecycle

- ENTERED — Result has been entered.
- VERIFIED — Result has been verified.
- CORRECTED — A previously verified result has been corrected and requires re-verification.

## 6. Report Status Lifecycle

- DRAFT — Report has been generated but not released.
- RELEASED — Report has been released.
- SUPERSEDED — An older released report has been replaced by a newer released version.
- CANCELLED — Report has been cancelled.

## 7. Important Business Validations

- Results can only be entered for samples in IN_PROCESS status.
- Duplicate results for the same ordered test are prevented.
- Duplicate parameter codes within a result are rejected.
- Only ENTERED or CORRECTED results can be verified.
- Only VERIFIED results can be corrected.
- Corrected results require re-verification.
- Report generation is rejected if any ordered test has a missing or unverified result.
- Only DRAFT reports can be released.
- An already released report cannot be released again.
- Organization-level access restrictions apply to results and reports.

## 8. Database Tables

| Table | Purpose |
|---|---|
| test_results | Stores test result information and verification status |
| result_details | Stores individual result parameters |
| result_history | Stores result verification and correction history |
| reports | Stores report versions and release status |
| report_result_snapshots | Stores frozen result data for generated reports |

These tables were already present in the initial database migration. No additional Flyway migration was required for this module.

## 9. Important APIs

| Operation | Method | Endpoint |
|---|---|---|
| Create Result | POST | /orders/{orderId}/order-tests/{orderTestId}/results |
| Get Result | GET | /results/{resultId} |
| Get Result History | GET | /results/{resultId}/history |
| Verify Result | PATCH | /results/{resultId}/verify |
| Correct Result | PATCH | /results/{resultId}/correct |
| Generate Report | POST | /orders/{orderId}/reports |
| Get Reports for Order | GET | /orders/{orderId}/reports |
| Get Report | GET | /reports/{reportId} |
| Release Report | PATCH | /reports/{reportId}/release |

All endpoints are under:

`/api/v1/organizations/{organizationId}`

## 10. Testing Performed

| Scenario | Observed Status |
|---|---:|
| Create result | 201 |
| Verify result | 200 |
| Generate report | 201 |
| Release report | 200 |
| Get report details | 200 |
| Generate report with missing result | 409 |
| Cross-organization report access blocked | 409 |
| Release an already released report | 409 |

## 11. Important Technical Concepts

- Spring Boot REST APIs
- Spring Data JPA
- Hibernate entity mapping
- DTO-based request and response handling
- Bean Validation
- Transaction management
- JSON result snapshots
- Multi-tenant data isolation
- Result lifecycle management
- Report versioning
- Audit history for result changes

## 12. Scope Note

This module uses synthetic demonstration data. Result parameters and reference ranges are supplied through requests; a separate test-parameter configuration system has not been implemented.

The application is a diagnostic laboratory operations platform, not a clinical decision-support system.
