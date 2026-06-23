# Implementation Plan: F01. User Authentication

**Prerequisites:**

- Java 21 (Temurin or equivalent)
- Maven 3.9+
- Node.js 20 LTS + Angular CLI 17
- A local PostgreSQL 16 instance available for Testcontainers (Docker Desktop or compatible runtime)
- Optional: a Docker-based GreenMail container or the embedded GreenMail dependency for local mail capture
- Environment variables required in production:
  - `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
  - `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` (AWS SES SMTP relay)
  - `APP_PUBLIC_BASE_URL` (used to construct the password-reset link)
- Empty repository root (`/backend` and `/frontend` will be created by this plan)

---

### Stage 1: Backend Bootstrap

**1. Maven Project Skeleton** - Create the Spring Boot 3 application module under `/backend` and declare the dependencies the auth domain needs across web, security, persistence, validation, sessions, mail, and the test toolchain. Reference the spec for the full dependency set and module structure.

**2. Environment Profiles** - Establish base and per-environment configuration so the application boots against H2 in development and against PostgreSQL in production, with the appropriate mail transport selected automatically. Reference the spec for the property layout and the profile separation.

**3. Spring Security Baseline** - Wire the security filter chain that protects every `/api/v1/**` route by default and explicitly allows the public auth routes. Reference the spec for the public-vs-protected matrix and the cookie attributes.

**4. Web and API Conventions** - Set the shared API base path and JSON content negotiation defaults so every later feature inherits consistent URL prefixes and response framing.

**5. Global Error Envelope** - Add the application-wide exception handler that translates validation, authentication, and domain failures into the shared error-response shape with the documented status codes. Reference the spec for the envelope contract and the error-code catalogue.

### Stage 2: Persistence Layer and Migrations

**6. Users Migration** - Add the first Flyway migration that creates the user table together with the uniqueness and lockout indexes the auth flow depends on. Reference the spec for the table schema and index definitions.

**7. Password Reset Tokens Migration** - Add the Flyway migration that creates the password-reset token table with its foreign key, hash storage, expiry, and lookup indexes. Reference the spec for the schema details.

**8. Session Storage Migration** - Add the Flyway migration that provisions the Spring Session JDBC schema so sessions survive restarts and can be horizontally replicated later.

**9. JPA Entities and Repositories** - Model the user and password-reset-token tables as JPA entities and expose them through Spring Data repositories with the lookup operations the service layer needs. Reference the spec for entity-to-table mapping and the required repository methods.

### Stage 3: Authentication Service and REST Endpoints

**10. Lockout Policy Component** - Encapsulate the rolling-window failed-attempt counter, lockout activation, and reset-on-success behavior in a dedicated component that the auth service delegates to. Reference the spec for the exact rule and the timing rules.

**11. Registration Use Case** - Implement the registration flow that validates uniqueness, hashes the password, persists the user, and starts a session on success. Reference the spec for inputs, error codes, and the auto-login side effect.

**12. Login Use Case** - Implement the login flow that consults the lockout policy, verifies credentials with a constant-time comparison, and establishes a session on success. Reference the spec for the generic-error contract and the locked-account response.

**13. Logout and Current-Session Use Cases** - Implement session teardown and the endpoint that returns the currently authenticated user for the front-end boot path. Reference the spec for the response shape of both operations.

**14. Auth REST Controller** - Expose the registration, login, logout, and current-session operations under the documented paths with request validation wired in. Reference the spec for paths, methods, and the request and response contracts.

**15. CSRF and Session Cookie Wiring** - Configure CSRF token issuance and the session cookie's transport attributes for both development and production. Reference the spec for the decision and the prod-vs-dev differences.

### Stage 4: Email Integration and Password Reset

**16. Mail Configuration** - Provide the mail sender beans per environment so password-reset messages route through GreenMail in development and through AWS SES in production. Reference the spec for the configuration layout.

**17. Email Service Abstraction** - Add a small service that the password-reset flow uses to render and dispatch the reset-link message, keeping transport details out of the domain service. Reference the spec for the inputs the service must accept.

**18. Forgot-Password Use Case** - Implement the flow that issues a single-use reset token, persists its hash with an expiry, and dispatches the email — without revealing whether the account exists. Reference the spec for the privacy-preserving response shape.

**19. Reset-Password Use Case** - Implement the flow that validates the supplied token, updates the password, marks the token consumed, and clears lockout state. Reference the spec for failure cases and status codes.

**20. Forgot-Password and Reset-Password Endpoints** - Expose the two password-reset operations under the documented paths with the documented request and response contracts.

### Stage 5: Frontend Authentication

**21. Angular Workspace Bootstrap** - Initialize the Angular 17 workspace under `/frontend` with the standalone application setup, routing, and HTTP client providers. Configure the dev proxy so the front end and the Spring Boot backend share an origin during development.

**22. Auth State Service** - Implement the front-end auth service that exposes the current user as a signal and offers the operations the views need. Reference the spec for the operation list and the signal shape.

**23. HTTP Interceptor for Credentialed Requests** - Register an interceptor that ensures every API call carries the session cookie and the CSRF token, so the front end and Spring Security agree on the request envelope.

**24. Route Guard** - Add the functional guard that redirects unauthenticated visitors to the login page while preserving the original destination, then attach it to the routes intended for later features.

**25. Registration Page** - Build the registration page with a Reactive Form whose client-side rules mirror the documented password and display-name policy, with success redirect and field-error rendering. Reference the spec for the validation contract.

**26. Login Page** - Build the login page with the generic-error UX and the lockout-aware error display. Reference the spec for the response shapes it must handle.

**27. Forgot-Password Page** - Build the forgot-password page that posts the email and shows the always-positive confirmation state regardless of whether the account exists.

**28. Reset-Password Page** - Build the reset-password page that picks up the token from the URL, posts the new password, and routes the user to the login screen on success. Reference the spec for the success and failure response handling.
