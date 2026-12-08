# Test Order Management

## 1. Overview

Test Order Management is the second part of Module 3 — Test Order & Sample Lifecycle.

It manages diagnostic test orders created for registered patients at an organization's branch.

The module allows an authorized organization administrator to:
- Create a test order for an existing patient.
- Add one or more diagnostic tests to an order.
- Calculate item subtotals and the total order amount.
- Retrieve an order by ID.
- Retrieve all orders belonging to an organization.

This implementation uses the existing database tables and integrates with Patient Management, Organization & Branch Management, and the Diagnostic Test catalog.

## 2. Business Requirements

The system must:

1. Allow only authorized organization administrators to manage orders.
2. Create orders only for patients belonging to the requested organization.
3. Allow orders only for active patients.
4. Validate that the selected branch belongs to the organization.
5. Allow orders only at active branches.
6. Validate that every diagnostic test belongs to the organization.
7. Allow only active diagnostic tests.
8. Prevent duplicate diagnostic tests within the same order.
9. Calculate prices and totals on the server.
10. Prevent clients from overriding diagnostic test prices.
11. Maintain organization-level data isolation.
12. Store order items and their pricing details.

## 3. Architecture

The implementation follows a layered Spring Boot architecture.

### Package structure

```text
com.diagnosticlab.catalog
    ├── domain
    │   └── DiagnosticTest.java
    └── repository
        └── DiagnosticTestRepository.java

com.diagnosticlab.order
    ├── controller
    │   └── TestOrderController.java
    ├── domain
    │   ├── TestOrder.java
    │   └── OrderTest.java
    ├── dto
    │   ├── CreateOrderRequest.java
    │   ├── CreateOrderItemRequest.java
    │   ├── OrderResponse.java
    │   └── OrderItemResponse.java
    ├── repository
    │   ├── TestOrderRepository.java
    │   └── OrderTestRepository.java
    └── service
        └── TestOrderService.java
```

### Responsibilities

| Layer | Responsibility |
|---|---|
| Controller | Exposes REST APIs and handles HTTP requests |
| Service | Implements order creation, validation and pricing logic |
| Repository | Performs database operations |
| Domain | Represents database entities |
| DTO | Defines API request and response structures |

## 4. Database Design

The implementation reuses three existing database tables. No duplicate tables were introduced for this functionality.

### 4.1 tests

Stores diagnostic test information.

Important columns:

- `id`
- `organization_id`
- `test_code`
- `test_name`
- `description`
- `price`
- `sample_type`
- `turnaround_time_hours`
- `status`
- `created_at`
- `updated_at`

The test catalog is organization-specific.

### 4.2 test_orders

Stores the main order information.

Important columns:

- `id`
- `organization_id`
- `branch_id`
- `patient_id`
- `order_number`
- `order_date`
- `status`
- `total_amount`

The order is associated with an organization, branch and patient.

### 4.3 order_tests

Stores the diagnostic tests included in an order.

Important columns:

- `id`
- `organization_id`
- `order_id`
- `test_id`
- `test_name_snapshot`
- `unit_price`
- `quantity`
- `subtotal`
- `status`

The item stores a snapshot of the test name and unit price at the time of order creation.

This preserves the historical order details if the diagnostic test catalog is updated later.

### 4.4 Database constraints

The existing schema provides important integrity controls:

- Organization-scoped uniqueness for diagnostic test identifiers and codes.
- Unique order number within an organization.
- Unique combination of order and diagnostic test.
- Foreign key relationships for organization, order, test, patient and branch.
- Quantity must be greater than zero.
- Unit price and subtotal cannot be negative.
- Subtotal must equal unit price multiplied by quantity.

## 5. API Endpoints

Base URL:

`/api/v1/organizations/{organizationId}/orders`

All endpoints require authentication.

### 5.1 Create Test Order

**POST** `/api/v1/organizations/{organizationId}/orders`

Creates a new order for an existing patient.

Request example:

```json
{
  "branchId": 7,
  "patientId": 2,
  "tests": [
    {
      "testId": 1,
      "quantity": 1
    },
    {
      "testId": 2,
      "quantity": 2
    }
  ]
}
```

The client sends only the diagnostic test ID and quantity. It cannot provide or override the price.

Successful response: `201 Created`

```json
{
  "id": 3,
  "branchId": 7,
  "patientId": 2,
  "orderNumber": "ORD-094C1E1BAA4F",
  "orderDate": "2026-12-08T00:00:00",
  "status": "CREATED",
  "totalAmount": 2100.00,
  "items": [
    {
      "testId": 1,
      "testName": "Complete Blood Count",
      "unitPrice": 500.00,
      "quantity": 1,
      "subtotal": 500.00,
      "status": "PENDING"
    },
    {
      "testId": 2,
      "testName": "Lipid Profile",
      "unitPrice": 800.00,
      "quantity": 2,
      "subtotal": 1600.00,
      "status": "PENDING"
    }
  ]
}
```

The values above illustrate the verified test scenario.

### 5.2 Get Order by ID

**GET** `/api/v1/organizations/{organizationId}/orders/{orderId}`

Retrieves an order belonging to the specified organization.

Successful response: `200 OK`

The response contains the order details and its associated test items.

### 5.3 Get All Orders

**GET** `/api/v1/organizations/{organizationId}/orders`

Retrieves orders belonging to the specified organization.

Successful response: `200 OK`

The response contains a list of order details.

## 6. Order Creation Workflow

The order creation process follows these steps:

1. Authenticate the request.
2. Verify the user's organization administrator access.
3. Validate that the branch exists within the organization.
4. Check that the branch is active.
5. Validate that the patient exists within the organization.
6. Check that the patient is active.
7. Check for duplicate test IDs in the request.
8. Retrieve each diagnostic test within the organization.
9. Check that every diagnostic test is active.
10. Read the price from the database.
11. Calculate each item's subtotal.
12. Calculate the total order amount.
13. Generate an order number.
14. Save the main order.
15. Save its associated order items.
16. Return the order response.

## 7. Pricing Calculation

Pricing is calculated on the server using `BigDecimal`.

Formula:

`Subtotal = Unit Price × Quantity`

`Total Amount = Sum of All Item Subtotals`

Example:

| Diagnostic Test | Unit Price | Quantity | Subtotal |
|---|---:|---:|---:|
| CBC | 500.00 | 1 | 500.00 |
| Lipid Profile | 800.00 | 2 | 1600.00 |
| **Total** | | | **2100.00** |

The service retrieves the current catalog price from the database.

This prevents a client from submitting an unauthorized price.

## 8. Order Number Generation

The service generates an order number using a UUID-based value.

Format:

`ORD-` followed by 12 uppercase hexadecimal characters.

Example:

`ORD-094C1E1BAA4F`

The service checks whether the generated number already exists within the organization before saving the order.

The database uniqueness constraint provides an additional integrity safeguard.

Concurrent collision handling and retry behavior beyond the existence check are not yet implemented.

## 9. Security and Tenant Isolation

The implementation reuses the existing organization authorization mechanism.

### Implemented controls

- JWT authentication is required.
- Organization administrator authorization is checked through `OrganizationService`.
- Branch lookup is organization-scoped.
- Patient lookup is organization-scoped.
- Diagnostic test lookup is organization-scoped.
- Order retrieval is organization-scoped.
- Order listing is organization-scoped.
- Inactive branches, patients and diagnostic tests are rejected.

### Cross-organization protection

A user authorized for Organization A cannot access orders by supplying Organization B's ID.

The organization authorization check rejects unauthorized access before order operations proceed.

## 10. Validation and Exception Handling

The request DTO uses Jakarta Bean Validation.

Implemented request validations include:

- Branch ID must not be null or invalid.
- Patient ID must not be null or invalid.
- The test list cannot be empty.
- Each test ID must be valid.
- Quantity must be greater than zero.

Business validations include:

- Branch must exist and be active.
- Patient must exist and be active.
- Diagnostic test must exist and be active.
- Duplicate tests are not allowed in one order.

### HTTP error responses

| Scenario | HTTP Status |
|---|---:|
| Successful order creation | 201 |
| Successful order retrieval | 200 |
| Invalid request data | 400 |
| Missing or invalid authentication | 401 |
| Unauthorized organization access | 403 |
| Branch not found | 404 |
| Patient not found | 404 |
| Diagnostic test not found | 404 |
| Inactive branch, patient or test | 409 |
| Duplicate tests in one order | 409 |
| Database integrity conflict | 409 |

## 11. Order and Item Status

### Order status

The initial order status is:

`CREATED`

### Order item status

The initial item status is:

`PENDING`

The existing database schema supports the following item statuses:

- `PENDING`
- `PROCESSING`
- `RESULT_ENTERED`
- `VERIFIED`
- `CANCELLED`

The current Test Order APIs create and retrieve orders. They do not yet implement order cancellation or item status transition APIs.

Further lifecycle transitions will be addressed as the module evolves.

## 12. Unit Testing

Test class:

`src/test/java/com/diagnosticlab/order/service/TestOrderServiceTest.java`

The following five unit tests are implemented:

1. `shouldCreateOrderSuccessfully`
2. `shouldRejectOrderWhenBranchDoesNotExist`
3. `shouldRejectOrderWhenPatientIsInactive`
4. `shouldRejectInactiveDiagnosticTest`
5. `shouldRejectDuplicateTestsInSameOrder`

All five tests passed in the final full-suite run.

## 13. Postman Verification

The following scenarios were manually verified:

| Scenario | Expected | Verified |
|---|---:|---|
| Create order successfully | 201 | Yes |
| Get order by ID | 200 | Yes |
| Get organization orders | 200 | Yes |
| Access another organization's order | 403 | Yes |
| Patient not found | 404 | Yes |
| Branch not found | 404 | Yes |
| Diagnostic test not found | 404 | Yes |
| Inactive patient | 409 | Yes |
| Inactive diagnostic test | 409 | Yes |
| Duplicate tests | 409 | Yes |
| Quantity zero | 400 | Yes |
| Empty test list | 400 | Yes |
| Missing authentication | 401 | Yes |

### Database verification

Order creation was verified against the database.

The saved `test_orders` record contained the expected organization, branch, patient, order number, status and total amount.

The corresponding `order_tests` records contained the expected diagnostic test IDs, price snapshots, quantities, subtotals and item statuses.

The verified example order had a total amount of `2100.00`.

## 14. Full Project Test Results

The final full Maven test run reported:

| Test Class | Tests |
|---|---:|
| BranchServiceTest | 15 |
| OrganizationServiceTest | 15 |
| PasswordResetServiceTest | 11 |
| RefreshTokenCleanupServiceTest | 3 |
| RefreshTokenServiceTest | 7 |
| SignupServiceTest | 1 |
| UnverifiedSignupCleanupServiceTest | 5 |
| TestOrderServiceTest | 5 |
| PatientServiceTest | 9 |
| **Total** | **71** |

Final result:

- Tests run: 71
- Failures: 0
- Errors: 0
- Skipped: 0
- Maven result: BUILD SUCCESS

## 15. Current Scope and Future Improvements

The following capabilities are not part of the current verified implementation:

1. Order update and cancellation APIs.
2. Order item status transition APIs.
3. Pagination and filtering for order listing.
4. Optimized bulk retrieval of order items to avoid repeated repository queries.
5. Explicit retry handling for concurrent order number collisions.
6. Additional integration and concurrency tests.
7. Advanced order audit history.

These should be considered future improvements rather than completed functionality.

## 16. Module 3 Progress

Module 3 — Test Order & Sample Lifecycle contains three related parts:

1. Patient Management — implemented and merged.
2. Test Order Management — implementation and verification completed; GitHub merge pending.
3. Sample Lifecycle Management — pending.

Test Order Management reuses Patient Management and Organization & Branch Management capabilities.

Sample collection, accessioning and processing are outside the scope of this part and will be implemented in the Sample Lifecycle part.

---

**Document:** Test_Order_Module.md
**Project:** Diagnostic Lab Operations Platform
**Module:** Module 3 — Test Order & Sample Lifecycle
**Part:** Test Order Management
**Implementation status:** Completed and verified locally; GitHub merge pending.
