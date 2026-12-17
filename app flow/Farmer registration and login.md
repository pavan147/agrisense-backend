# Farmer registration, login and profile

**What you are testing**  
A new farmer can create an account, sign in and see their own details. Someone without a valid login token cannot see the profile.

**Flow**  
Register → Receive a user ID → Log in → Receive a token → Use the token to view the profile

## Before you start

**Local Swagger UI** · [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)

In IntelliJ, select **AgriSense Local** and click **Run**. This starts `com.agrisense.AgriSenseApplication` with the `local` profile. Wait for `Started AgriSenseApplication` before opening Swagger.

Use a test database and a made-up email address. If the backend is already running locally, open Swagger UI above. Otherwise, follow the [local setup instructions](../README.md#local-setup) and run this command from the project folder.

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

In Swagger, expand an endpoint, click **Try it out**, enter the request body if needed and click **Execute**. Read the **Server response** section. The examples under **Responses** are documentation.

If Swagger already has a token, click **Authorize → Logout → Close** before starting.

## 1. Register a farmer

**POST** `http://localhost:8080/api/v1/auth/register`

Open **POST /api/v1/auth/register**. Replace the example body with the following JSON. Change `asha01` to a new value if you have used this email before.

```json
{
  "firstName": "Asha",
  "lastName": "Patil",
  "mobileNumber": "9876543210",
  "email": " Asha01@Example.com ",
  "password": "Example@123"
}
```

The spaces and capital letters in the email are intentional. The application trims the email, converts it to lowercase, stores a password hash and assigns the FARMER role automatically.

**Expected result** — HTTP 201. Write down the returned user ID. Your number may differ.

```json
{
  "userId": 1,
  "message": "User registered successfully"
}
```

**Try a duplicate** — Change only the email to `asha01@example.com` and execute again. Expect HTTP 409 with `DUPLICATE_EMAIL`. Continue with the original account.

## 2. Check that the profile is private

**GET** `http://localhost:8080/api/v1/users/me`

Open **GET /api/v1/users/me** and execute it before signing in.

**Expected result** — HTTP 401 with `UNAUTHORIZED`. No farmer details appear. Registration alone does not sign the farmer in.

## 3. Log in

**POST** `http://localhost:8080/api/v1/auth/login`

Open **POST /api/v1/auth/login**. Use the email from step 1 in lowercase and the same password.

```json
{
  "email": "asha01@example.com",
  "password": "Example@123"
}
```

**Expected result** — HTTP 200. The response contains an `accessToken`, a `tokenType` of `Bearer` and an `expiresIn` value in seconds. The default is 900 seconds (15 minutes).

Copy only the value of `accessToken`, without quotation marks. Keep it out of screenshots and bug reports.

## 4. View the farmer’s profile

**GET** `http://localhost:8080/api/v1/users/me`

1. Click **Authorize** at the top of Swagger.
2. Paste the token into **bearerAuth**. Swagger adds the word `Bearer` for you.
3. Click **Authorize**, then **Close**.
4. Execute **GET /api/v1/users/me** again.

**Expected result** — HTTP 200. Compare the response with the account you created.

```json
{
  "userId": 1,
  "firstName": "Asha",
  "lastName": "Patil",
  "email": "asha01@example.com",
  "mobileNumber": "9876543210",
  "roles": ["FARMER"],
  "status": "ACTIVE"
}
```

The ID must match step 1. The email should be lowercase with no surrounding spaces. Neither the password nor its hash should appear.

### Check the protected health endpoint

With Swagger still authorized, execute **GET** `http://localhost:8080/health`. Expect HTTP 200 with `{"status":"UP"}`. After **Authorize → Logout**, the same request should return 401. Opening the URL in a separate browser tab also omits Swagger’s authorization header.

## 5. Check that the account survives a restart

Restart the local backend using the same database. Open Swagger again and repeat steps 3 and 4 without registering again. The same credentials should work and the profile should show the original ID and FARMER role.

On local startup, Hibernate creates missing tables in the existing database. The application adds missing ADMIN and FARMER roles. It does not create an administrator account. Outside the local profile, Hibernate checks an existing schema instead of creating tables.

If you have database access, run this query before and after restarting. Each role should appear once both times.

```sql
SELECT name, COUNT(*) AS copies
FROM roles
WHERE name IN ('ADMIN', 'FARMER')
GROUP BY name;
```

## What else can go wrong?

Use **Authorize → Logout** to clear the Swagger token before testing registration or login. For registration checks, use a new email and change one field at a time.

| Try this | Expected result |
|---|---|
| Register with mobile number `123` | 400 VALIDATION_FAILED. Enter 10 to 15 digits. |
| Register with password `abc123` | 400 VALIDATION_FAILED. Use at least 8 characters and at most 72 UTF-8 bytes. |
| Add `"role": "ADMIN"` to the registration body | 400 VALIDATION_FAILED. A farmer cannot choose an administrator role. |
| Log in with the correct email and a wrong password | 401 AUTHENTICATION_FAILED with “Invalid credentials”. |
| Keep the token from step 3 and request the profile after its lifetime has elapsed | 401 UNAUTHORIZED. Log in again and authorize with the new token to restore access. |
