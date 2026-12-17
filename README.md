# AgriSense backend

FR-01 provides public farmer registration, password login and a bearer-authenticated profile.
The application uses Spring Boot 4, Java 17, MySQL 8 and Maven Wrapper.

## Local setup

1. Install a JDK (17 or 25 recommended), set JAVA_HOME, and start MySQL 8 on port 3306.
2. Create the database if needed with `CREATE DATABASE IF NOT EXISTS agrisense_db CHARACTER SET utf8mb4;`.
   The service account needs table creation, alteration and application read/write permissions.
3. Create `local-secrets.properties` in the repository root if absent. This file is ignored by Git
   and loaded only with the local profile. Replace both placeholders below. Generate an independent
   Base64 key with `openssl rand -base64 32` or the PowerShell snippet below.

```properties
DB_USERNAME=root
DB_PASSWORD=<local mysql password>
JWT_SECRET=<base64 of at least 32 random bytes>
```

```powershell
$key = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($key)
[Convert]::ToBase64String($key)
```

4. Start from the repository root.

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

On Unix use `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`.
The local profile uses Hibernate update to create or extend users, roles and user_roles.
A startup runner inserts missing ADMIN and FARMER roles locally. The old SQL scripts are inactive.
Other profiles validate an existing schema and require preconfigured roles. Timestamps use UTC.

[Swagger UI](http://localhost:8080/swagger-ui/index.html) and [OpenAPI JSON](http://localhost:8080/v3/api-docs)
are enabled locally. Paste the access token into Swagger's Authorize dialog.
The [health endpoint](http://localhost:8080/health) requires a valid bearer token and reports liveness.

## Environment

Environment variables override the local file. Outside local development, inject credentials and a
separate signing key through the deployment environment. Use a dedicated MySQL account and HTTPS.

| Variable | Default |
| --- | --- |
| DB_URL | jdbc:mysql://localhost:3306/agrisense_db |
| DB_USERNAME | required |
| DB_PASSWORD | required |
| JWT_SECRET | required, Base64-encoded random HS256 key |
| JWT_EXPIRATION_SECONDS | 900 |
| JWT_ISSUER | agrisense |
| CORS_ORIGINS | empty, locally http://localhost:5173,http://localhost:3000 |

## Requests

These Bash examples use curl and jq. Use a disposable development password.
Registration accepts 10 to 15 digits for mobile numbers and at least eight password characters
within 72 UTF-8 bytes. Email addresses are trimmed and lowercased. Unknown fields are rejected.

```bash
base=http://localhost:8080/api/v1
curl -i "$base/auth/register" -H 'Content-Type: application/json' \
  -d '{"firstName":"Pavan","lastName":"Gawande","email":"pavan@example.com","mobileNumber":"9876543210","password":"Example@123"}'

token=$(curl -fsS "$base/auth/login" -H 'Content-Type: application/json' \
  -d '{"email":"pavan@example.com","password":"Example@123"}' | jq -er .accessToken)

curl -i "$base/users/me" -H "Authorization: Bearer $token"
```

Registration returns 201, invalid requests 400 and duplicate email 409. Login returns 200 with
accessToken, tokenType and expiresIn. Invalid credentials and inactive accounts return 401.
The profile returns 200 with user details and roles. Every bearer request checks the current
account and roles in MySQL. Invalid, expired or deactivated tokens return 401.

## Tests

Run `./mvnw clean verify` (Windows `.\mvnw.cmd clean verify`) with Docker available.
MockMvc exercises the security chain against MySQL 8.4 via Testcontainers.

Without Docker, create an **empty disposable** local database named agrisense_test_ followed by
12 lowercase hexadecimal characters. Set AGRISENSE_TEST_SCHEMA to that name and run the same build
using the local MySQL credentials. The suite clears user and assignment rows and temporarily adds a
foreign key to verify rollback. Drop only the disposable database afterwards and unset the variable.
