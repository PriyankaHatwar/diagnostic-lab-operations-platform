
# IAM & Authentication Module

## 1. Module Overview

The Identity and Access Management (IAM) module manages user identity, authentication, account verification, password recovery, and secure access to the Diagnostic Lab Operations Platform.

It provides authentication and authorization support for a multi-tenant diagnostic laboratory SaaS application.

### Main Responsibilities

- User signup and organization registration
- User login and logout
- Email verification using OTP
- JWT-based authentication
- Refresh-token rotation
- Forgot password and password reset
- Login attempt tracking and account lockout
- Account and token lifecycle management
- Organization membership and role assignment

## 2. Technology Stack

- Java 21
- Spring Boot 3.5.7
- Spring Security
- Spring Data JPA
- Hibernate
- MySQL 8.4
- Flyway
- JWT using HS256
- BCrypt password hashing
- Maven
- JUnit 5 and Mockito

## 3. Signup Workflow

The signup process registers an organization and its first administrator.

### Workflow

1. Receive organization name, administrator name, email, and password.
2. Normalize the email address.
3. Check whether the email already exists.
4. Find the ORGANIZATION_ADMIN role.
5. Create the organization.
6. Create the user account.
7. Hash the password using BCrypt.
8. Create an active organization membership.
9. Assign the ORGANIZATION_ADMIN role.
10. Generate a six-digit email verification OTP.
11. Store the HMAC-SHA256 OTP hash.
12. Set OTP expiry to five minutes.
13. Send the OTP to the registered email address.

The signup operation uses a database transaction.

The user is initially active but cannot log in until email verification is completed.

## 4. Login Workflow

1. Normalize the email address.
2. Check recent failed login attempts.
3. Reject requests when the account identifier is locked.
4. Find the user by email.
5. Validate account status.
6. Verify the password using BCrypt.
7. Check email verification status.
8. Generate a JWT access token.
9. Create a refresh token.
10. Record the successful login attempt.
11. Return the access token and refresh token.

Invalid credentials produce a generic authentication error.

### Login Attempt Protection

- Maximum failed attempts: 5
- Rolling lockout window: 15 minutes
- Failed attempts are stored in the database.
- Login attempt recording uses a separate transaction with REQUIRES_NEW.
- IP address is recorded for audit purposes.
- Lockout is based on the email identifier.

Redis-based distributed rate limiting is not implemented.

## 5. Email Verification

Email verification confirms ownership of the registered email address.

### OTP Configuration

| Setting | Value |
|---|---|
| OTP length | 6 digits |
| OTP validity | 5 minutes |
| Maximum failed attempts | 5 |
| Maximum requests per hour | 3 |
| Resend cooldown | 60 seconds |
| OTP storage | HMAC-SHA256 hash |

The raw OTP is sent by email and is not stored in the database.

After successful verification:
- The OTP is consumed.
- The user's email verification status is updated.
- The verification timestamp is recorded.

Resend requests are subject to cooldown and hourly request limits.

## 6. JWT Authentication

The application uses signed JWT access tokens.

### Access Token Configuration

| Property | Value |
|---|---|
| Algorithm | HS256 |
| Issuer | diagnostic-lab-operations-platform |
| Expiration | 15 minutes |
| Subject | User ID |
| Additional claims | Email and token_version |

The JWT secret is supplied through the JWT_SECRET environment variable.

The application validates:
- JWT signature
- Issuer
- Expiration and standard timestamp claims
- User account status
- Token version

A token is rejected if its user account is inactive or its token version does not match the current database value.

## 7. Refresh Token Management

Refresh tokens provide a way to obtain new access tokens without asking the user to log in again.

### Token Generation

- Uses SecureRandom.
- Generates 32 random bytes.
- Encodes the token using URL-safe Base64 without padding.
- Stores only the SHA-256 hash in the database.
- Returns the raw token to the client.

### Refresh Token Rotation

1. Receive the existing refresh token.
2. Calculate its SHA-256 hash.
3. Find and lock the matching database record.
4. Validate expiration and revocation status.
5. Verify that the user account is active.
6. Generate a replacement refresh token.
7. Save the replacement token.
8. Revoke the old token.
9. Link the old token to its replacement.
10. Generate and return a new access token.

Pessimistic locking protects against concurrent rotation of the same refresh token.

### Refresh Token Expiration

- Refresh token validity: 30 days.
- Expired tokens are cleaned up by a scheduled job.
- Cleanup runs daily at 2:00 AM.
- Maximum deletion batch: 500 records per execution.

The cleanup process removes expired tokens while preserving the replacement-chain deletion order.

## 8. Logout

Logout revokes the supplied refresh token.

The operation is idempotent:
- A valid active token is revoked.
- An already revoked token is not revoked again.
- An unknown token is ignored.

The endpoint returns HTTP 204 when the operation completes.

## 9. Password Reset

The password reset workflow allows verified active users to recover account access.

### Forgot Password

- Uses a generic response to avoid exposing whether an email is registered.
- Generates a secure random token.
- Stores only its SHA-256 hash.
- Token validity: 15 minutes.
- Maximum requests per hour: 3.
- Cooldown: 60 seconds.
- Previous active reset tokens are revoked.

If email delivery fails, the newly generated reset token is revoked.

### Reset Password

1. Hash the submitted reset token.
2. Find the matching token.
3. Lock the user record.
4. Lock and validate the reset token.
5. Verify token expiry, consumption, and revocation status.
6. Verify the user is active and email verified.
7. Hash the new password using BCrypt.
8. Update the user's password.
9. Increment token_version.
10. Consume the reset token.
11. Revoke other active password reset tokens.
12. Revoke active refresh tokens.

Incrementing token_version invalidates previously issued access tokens.

## 10. Unverified Signup Cleanup

A scheduled cleanup service handles users who never complete email verification.

### Cleanup Rules

- Runs daily at 2:30 AM.
- Processes records in batches of 100.
- Selects unverified active users older than 24 hours.
- Uses pessimistic locking and rechecks eligibility.
- Changes the account status to EXPIRED.
- Preserves the original email in expired_email.
- Changes the current email to an internal placeholder.
- Increments token_version.
- Invalidates active email verification tokens.
- Revokes active refresh tokens.
- Revokes active password reset tokens.
- Expires the user's organization memberships.

Preserving the original email separately allows a fresh signup using that email address.

## 11. Database Design

The IAM module uses relational database tables to manage identity and security information.

Important tables include:

- users
- organizations
- memberships
- roles
- membership_roles
- refresh_tokens
- email_verification_tokens
- password_reset_tokens
- login_attempts

Flyway manages database schema changes.

Hibernate uses the validate setting to check entity mappings against the database schema.

## 12. Security Measures

Implemented security measures:

- BCrypt password hashing with strength 12.
- Secure random OTP and refresh-token generation.
- HMAC-SHA256 hashing for OTP storage.
- SHA-256 hashing for refresh and password reset tokens.
- JWT signature and issuer validation.
- Token expiration validation.
- Account status and token-version validation.
- Refresh-token rotation.
- Pessimistic locking for sensitive token operations.
- Generic invalid credential responses.
- Login attempt tracking and lockout.
- Email verification before login.
- Transactional database operations.
- Environment-based secret configuration.

## 13. Authentication API Endpoints

Base path: `/api/v1/auth`

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /signup | Register organization and administrator |
| POST | /login | Authenticate user |
| POST | /refresh | Rotate refresh token |
| POST | /logout | Revoke refresh token |
| POST | /verify-email | Verify email OTP |
| POST | /resend-otp | Request another OTP |
| POST | /forgot-password | Request password reset |
| POST | /reset-password | Reset password |

## 14. Important HTTP Status Codes

| HTTP Status | Meaning |
|---|---|
| 200 | Successful request |
| 201 | Resource created |
| 204 | Successful logout with no response body |
| 400 | Invalid request or password reset token |
| 401 | Invalid credentials or refresh token |
| 409 | Duplicate email or database/business conflict |

Actual response messages depend on the endpoint and exception handler.

## 15. Testing

The IAM module uses JUnit 5 and Mockito for unit testing.

Test coverage includes:

- Signup service behavior
- Duplicate email handling
- Password hashing and account creation
- Login success and failure
- Login attempt tracking
- Email verification
- OTP expiry and failed attempts
- OTP resend limits
- Password reset
- Refresh-token rotation
- Refresh-token revocation
- Unverified signup cleanup
- Expired email reuse

The complete Maven test suite passed during the final IAM review.

Command used:

`mvn clean test`

Unit tests verify service behavior and mocked dependencies. They do not automatically prove every database-level or end-to-end scenario.

## 16. Known Limitations and Future Enhancements

The following are not claimed as implemented:

- Redis-based distributed rate limiting.
- Distributed scheduling lock for multiple application instances.
- Transactional outbox for reliable email delivery.
- Production deployment and cloud infrastructure.
- End-to-end testing of every authentication scenario against a deployed environment.

These can be considered future enhancements.

## 17. Conclusion

The IAM module provides the identity and authentication foundation for the Diagnostic Lab Operations Platform.

It supports secure account registration, authentication, email verification, token lifecycle management, password recovery, and account cleanup.

The module is implemented as part of a modular monolith using Spring Boot, Spring Security, JPA, MySQL, and Flyway.
