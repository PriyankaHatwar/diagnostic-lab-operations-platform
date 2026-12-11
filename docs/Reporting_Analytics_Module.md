# Reporting & Analytics Module

## 1. Business Purpose

The Reporting & Analytics module provides organization-level operational insights for diagnostic laboratories.

It helps Organization Admins understand:
- Total test orders
- Total revenue from test orders
- Total collected samples
- Released reports
- Order status breakdown
- Sample status breakdown
- Report status breakdown
- Branch-wise operational performance

This module provides operational analytics. It is not a clinical decision-making system.

## 2. APIs

Base URL:

`/api/v1/organizations/{organizationId}/analytics`

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/dashboard` | Overall dashboard summary |
| GET | `/orders` | Order count and status breakdown |
| GET | `/samples` | Sample count and status breakdown |
| GET | `/reports` | Report status breakdown |
| GET | `/branches` | Branch-wise order and sample analytics |

All endpoints require organization-level authorization.

## 3. Dashboard Summary

The dashboard returns:

- `totalOrders`: Total orders in the selected period.
- `totalRevenue`: Sum of order total amounts.
- `totalSamples`: Total samples collected.
- `releasedReports`: Number of released reports.

Revenue is calculated from existing test-order amounts.

## 4. Order Analytics

Returns:
- Total number of orders.
- Order status breakdown.

The current implementation uses the statuses available in the Test Order module.

## 5. Sample Analytics

Returns:
- Total collected samples.
- Rejected sample count.
- Sample status breakdown.

Sample statuses include:
- COLLECTED
- ACCESSIONED
- IN_PROCESS
- REJECTED
- CANCELLED

## 6. Report Analytics

Returns report counts grouped by report status.

Available report statuses:
- DRAFT
- RELEASED
- SUPERSEDED
- CANCELLED

The report status breakdown uses the report creation date for date filtering.

## 7. Branch Analytics

Provides branch-wise:
- Total orders
- Total revenue
- Total samples

Only branches with relevant orders or samples in the selected period are returned.

## 8. Date Filters

All analytics endpoints support optional:

- `startDate`
- `endDate`

Expected format:

`yyyy-MM-dd'T'HH:mm:ss`

Example:

`?startDate=2026-12-01T00:00:00&endDate=2026-12-12T23:59:59`

Date filtering uses the following fields:

| Metric | Date field |
|---|---|
| Orders and revenue | orderDate |
| Samples | collectedAt |
| Released reports | releasedAt |
| Report status breakdown | createdAt |

If startDate is after endDate, the API returns HTTP 400.

## 9. Technical Implementation

Package:

`com.diagnosticlab.reporting`

Main components:

- `ReportingController`: Exposes analytics REST APIs.
- `ReportingService`: Applies authorization and combines analytics results.
- `ReportingRepository`: Executes aggregate JPQL queries.
- DTO classes: Return structured analytics responses.

The service uses read-only transactions.

Separate aggregate queries are used for different metrics to avoid incorrect counts and revenue caused by joining multiple one-to-many relationships.

No new database migration was required.

## 10. Security

- Analytics are scoped to an organization.
- Organization Admin authorization is checked before returning analytics.
- Cross-organization access is restricted through the existing authorization service.
- The module reuses the existing IAM and organization authorization implementation.

## 11. Validation Performed

The following API requests returned HTTP 200 with a valid Organization Admin token:

- Dashboard
- Order Analytics
- Sample Analytics
- Report Analytics
- Branch Analytics

Date filter validation:
- Valid date range: HTTP 200
- Invalid date range: HTTP 400

Maven test execution completed successfully.

## 12. Current Scope and Future Improvements

Current implementation provides basic operational analytics using existing application data.

Possible future improvements:
- More advanced revenue and trend reports.
- Export analytics to CSV or PDF.
- Dashboard caching for larger datasets.
- Scheduled report generation.
- Additional performance monitoring for aggregate queries.

These are future enhancements, not currently implemented features.
