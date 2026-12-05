
# IAM & Authentication – Interview Questions and Answers

## Section 1: Most Important Questions

### 1. What is IAM?

IAM stands for Identity and Access Management. It manages user identity, authentication, and authorization.

In my project, IAM handles signup, login, email verification, password reset, JWT authentication, refresh tokens, and account security.

### 2. What is the difference between authentication and authorization?

Authentication verifies who the user is.

Authorization checks what the authenticated user is allowed to access.

For example, login is authentication, while checking whether a user has the ORGANIZATION_ADMIN role is authorization.

### 3. Explain the signup flow in your project.

First, I normalize the email and check for duplicates. Then I create the organization, user, membership, and administrator role assignment.

I hash the password using BCrypt, generate a six-digit OTP, store its HMAC-SHA256 hash, and send the OTP by email.

The user must verify the email before logging in.

### 4. Why do you use BCrypt for password hashing?

BCrypt is a password-hashing algorithm designed to make password cracking expensive.

It uses a salt and a configurable work factor. In my project, I use BCrypt with strength 12.

### 5. What is JWT?

JWT stands for JSON Web Token. It is a signed token used to carry claims between the client and server.

In my project, JWT is used for stateless access-token authentication.

### 6. What is the difference between access token and refresh token?

An access token is short-lived and is used to access protected APIs.

A refresh token has a longer lifetime and is used to generate a new access token.

In my project, the access token expires in 15 minutes and the refresh token expires in 30 days.

### 7. Why do you use refresh-token rotation?

Refresh-token rotation improves security.

Whenever a refresh token is used, the old token is revoked and a new refresh token is generated. This prevents continued use of the old token.

### 8. How do you store refresh tokens securely?

I generate refresh tokens using SecureRandom and store only their SHA-256 hashes in the database.

The raw token is returned to the client but is not stored in the database.

### 9. How do you handle invalid login attempts?

I maintain a login_attempts table.

If an identifier has five failed attempts within the last 15 minutes, further login attempts are blocked during that rolling window.

I also store the IP address for audit purposes.

### 10. How do you secure password reset?

I generate a secure random reset token and store only its SHA-256 hash.

The token is valid for 15 minutes. After successful password reset, I increment token_version and revoke active refresh tokens.

### 11. How do you invalidate an already issued JWT?

I use a token_version claim.

The token contains the user's current token version. During authentication, the application compares it with the current database value.

If the values do not match, the JWT is rejected.

### 12. How do you protect organization data?

I use organization membership to establish tenant access.

The application checks the user's active membership in the requested organization before allowing organization-scoped operations.

---

## Section 2: Essential Implementation Questions

### 13. Why do you normalize email addresses?

I trim whitespace and convert email addresses to lowercase before storing or searching.

This helps prevent duplicate accounts caused by differences in letter case or surrounding spaces.

### 14. Why do you use a database unique constraint on email?

The service-level duplicate check improves the user experience, but two concurrent requests can pass that check simultaneously.

The database unique constraint provides the final protection against duplicate emails.

### 15. Why is signup transactional?

Signup creates multiple related records: organization, user, membership, role assignment, and verification token.

Using `@Transactional` ensures that database changes are rolled back if a required operation fails.

### 16. What is the purpose of the membership table?

The membership table connects users with organizations.

It allows one user to belong to multiple organizations and supports tenant-specific access control.

### 17. How do you assign the administrator role?

During signup, the backend retrieves the ORGANIZATION_ADMIN role and creates a membership-role association.

The client cannot choose its own role during signup.

### 18. Why do you use OTP for email verification?

OTP provides a simple way to verify ownership of an email address before allowing login.

My implementation uses a six-digit OTP with a five-minute expiry.

### 19. Why do you store an OTP hash instead of the raw OTP?

Storing only the HMAC-SHA256 hash reduces the risk of exposing usable OTPs if the database is compromised.

The application uses the configured OTP hash secret to generate and verify hashes.

### 20. What protections do you have for OTP requests?

I enforce:
- Five maximum failed verification attempts.
- Three OTP requests per hour.
- A 60-second resend cooldown.
- Five-minute OTP validity.

### 21. What is the purpose of `token_version`?

It allows the application to invalidate previously issued access tokens.

For example, after password reset, the token version is incremented. Older JWTs then fail validation.

### 22. Why do you use SHA-256 for refresh tokens?

Refresh tokens are high-entropy random values.

SHA-256 allows the application to store and look up a one-way hash instead of storing the raw token.

### 23. What is pessimistic locking?

Pessimistic locking locks a database row while a transaction is processing it.

I use it during refresh-token rotation to prevent two concurrent requests from successfully rotating the same token.

### 24. What happens if two requests use the same refresh token simultaneously?

The refresh-token repository uses `PESSIMISTIC_WRITE`.

The first transaction locks and processes the token. The second request waits and then sees that the old token has already been revoked.

### 25. What happens during logout?

The application hashes the supplied refresh token, finds its database record, and revokes it if it is still active.

Unknown or already revoked tokens are ignored, making logout idempotent.

### 26. Explain your forgot-password workflow.

The application returns a generic response, checks eligibility and request limits, generates a secure random token, stores its SHA-256 hash, and sends the raw token by email.

The token expires after 15 minutes.

### 27. What happens if password-reset email delivery fails?

The newly generated reset token is revoked and the application returns a generic response.

This prevents an unusable reset token from remaining active.

### 28. What happens after a successful password reset?

The new password is BCrypt-hashed, the user token version is incremented, the reset token is consumed, other active reset tokens are revoked, and active refresh tokens are revoked.

### 29. How do you handle unverified accounts that never complete signup?

A scheduled cleanup service identifies unverified active users older than 24 hours.

It expires their accounts, invalidates related tokens, revokes refresh tokens, and expires memberships.

It preserves the original email separately so that the email can be used for a fresh signup.

### 30. Why do you use `REQUIRES_NEW` for login-attempt recording?

It creates a separate transaction for recording login attempts.

This allows failed-attempt records to commit even if the main login transaction rolls back.

### 31. What is the purpose of Flyway?

Flyway manages database schema changes through versioned SQL migration scripts.

It keeps database schema changes organized and repeatable across environments.

### 32. Why is `ddl-auto=validate` used?

It makes Hibernate validate entity mappings against the database schema without automatically creating or changing tables.

Flyway remains responsible for schema migrations.

---

## Section 3: Advanced and Follow-up Questions

### 33. What is the difference between encoding, encryption, and hashing?

Encoding changes data representation and is reversible.

Encryption protects data using a key and can be reversed with the correct key.

Hashing is a one-way transformation. Passwords and token hashes are examples in my project.

### 34. Why use BCrypt for passwords but SHA-256 for refresh tokens?

Passwords may have low entropy, so BCrypt's deliberately expensive computation helps resist brute-force attacks.

Refresh tokens are generated using 32 cryptographically secure random bytes, giving them high entropy. SHA-256 is suitable for storing their lookup hashes.

### 35. Why do you use HS256?

HS256 is a symmetric JWT signing algorithm. The same secret is used to sign and verify tokens.

It is suitable for my current application architecture, provided the secret is securely managed.

### 36. How do you manage JWT secrets?

I externalize the JWT secret using the JWT_SECRET environment variable instead of hardcoding it in source code.

### 37. What is the difference between stateless and stateful authentication?

In stateless authentication, the server does not maintain a traditional server-side session for every request.

In stateful authentication, the server maintains session information.

My application uses JWT access tokens but also stores refresh-token records in the database for revocation and rotation.

### 38. Is your authentication completely stateless?

No. Access-token authentication uses JWT, but refresh-token management and token-version validation depend on database records.

### 39. Why do you check account status during JWT validation?

A signed JWT can remain valid until expiry.

Checking the current account status allows the application to reject tokens belonging to inactive or expired accounts.

### 40. Why do you use a scheduled cleanup job?

It removes expired records and prevents security-related tables from growing indefinitely.

My refresh-token cleanup processes a maximum of 500 records per run.

### 41. Why does refresh-token cleanup delete tokens in a specific order?

A refresh token can reference its replacement token.

The cleanup query selects the oldest token in a chain first. After it is deleted, the next token can become eligible for deletion.

### 42. What is a rolling time window?

A rolling window calculates activity over a period relative to the current time.

For login protection, the application counts failed attempts within the previous 15 minutes rather than resetting at a fixed clock time.

### 43. What is the purpose of `@Transactional`?

It defines a database transaction boundary.

If a runtime exception causes rollback, database changes made within that transaction are rolled back together.

### 44. What is the purpose of `@Modifying` in Spring Data JPA?

It marks repository queries that perform update or delete operations rather than selecting entities.

### 45. What is the purpose of `clearAutomatically` and `flushAutomatically`?

`flushAutomatically` flushes pending changes before executing the modifying query.

`clearAutomatically` clears the persistence context afterward to avoid using stale managed entities.

### 46. What is a possible limitation of the current rate-limiting design?

Login attempts and OTP request limits are stored in the database.

Redis-based distributed rate limiting has not yet been implemented. A distributed solution would be useful when multiple application instances handle requests.

### 47. What happens if multiple application instances run scheduled cleanup?

Without a distributed scheduler lock, multiple instances could execute the same cleanup job.

A distributed lock or scheduler coordination mechanism is a future production enhancement.

### 48. How would you improve email delivery reliability?

I would consider a transactional outbox pattern.

The application would save an email event in the same database transaction, and a separate worker would deliver it with retry handling.

### 49. What testing approach did you use?

I used JUnit 5 and Mockito for service-level unit testing.

I covered positive and negative scenarios such as duplicate signup, invalid credentials, OTP expiry, refresh-token rotation, password reset, and account cleanup.

I also ran the complete Maven test suite using `mvn clean test`.

### 50. What would you improve in this IAM module in the future?

I would consider Redis-based distributed rate limiting, distributed scheduling locks, a transactional email outbox, and broader end-to-end integration testing.

---

## Section 4: Project Explanation

### 51. Explain your IAM module in one minute.

I developed the IAM module using Spring Boot and Spring Security.

It handles user signup, organization registration, email verification, login, JWT-based authentication, refresh-token rotation, logout, and password recovery.

For security, I use BCrypt for passwords, HMAC-SHA256 for OTP storage, SHA-256 for refresh and password reset token storage, and token-version validation for access-token invalidation.

I also implemented login-attempt tracking, account lockout, scheduled cleanup, and transactional service operations.

I used JUnit 5 and Mockito for unit testing, and the complete Maven test suite passed.

### 52. What was your main technical challenge?

One important challenge was managing token lifecycle securely.

I addressed it using refresh-token rotation, database locking, token revocation, and token-version validation.

This helped prevent reuse of old refresh tokens and allowed previously issued access tokens to be invalidated after important account changes.

---

## Study Priority

1. First prepare questions 1–12.
2. Then prepare questions 13–32 to explain your implementation.
3. Finally prepare questions 33–52 for deeper technical discussions.

**Interview rule:** Explain only what is implemented and verified. Clearly identify Redis distributed rate limiting, distributed scheduling locks, and the transactional email outbox as future enhancements.
