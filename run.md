# Running IssueFlow — Windows PowerShell Guide

---

## 1. Prerequisites

Install the following before proceeding:

| Tool | Version | Download |
|---|---|---|
| Java JDK | 21 | https://adoptium.net |
| Docker Desktop | Latest | https://www.docker.com/products/docker-desktop |
| Git | Any | https://git-scm.com |

Verify your installations:

```powershell
java -version
docker --version
docker compose version
```

Expected output:
```
openjdk version "21.x.x" ...
Docker version 27.x.x ...
Docker Compose version v2.x.x ...
```

---

## 2. Docker Startup

Docker Desktop must be running before starting the database.

**Start Docker Desktop** from the Start Menu, then wait until the system tray icon stops animating.

Verify Docker is ready:

```powershell
docker info
```

If you see `ERROR: Cannot connect to the Docker daemon`, Docker Desktop is not running yet.

---

## 3. PostgreSQL Startup

The project includes a `compose.yml` that starts a PostgreSQL instance with the correct credentials.

**Start the database:**

```powershell
docker compose up -d
```

**Verify the container is running:**

```powershell
docker compose ps
```

Expected output:
```
NAME                SERVICE   STATUS    PORTS
issueflow-db-1      db        running   0.0.0.0:5432->5432/tcp
```

**Database connection details** (already configured in `application.yaml`):

| Setting | Value |
|---|---|
| Host | `localhost` |
| Port | `5432` |
| Database | `issueflow` |
| Username | `issueflow` |
| Password | `issueflow` |

**Seed an initial user** (required for first login):

```powershell
docker exec -it issueflow-db-1 psql -U issueflow -d issueflow -c "INSERT INTO users (username, email, password_hash, full_name, role, created_at, updated_at) VALUES ('admin', 'admin@example.com', '\$2a\$10\$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Admin User', 'ADMIN', NOW(), NOW());"
```

> The password for this user is `password`.

**Stop the database when done:**

```powershell
docker compose down
```

---

## 4. Spring Boot Startup

From the project root directory (`issueflow-java`):

```powershell
.\mvnw.cmd spring-boot:run
```

The application starts on `http://localhost:8080`.

Look for this line to confirm startup is complete:

```
Started IssueFlowApplication in X.XXX seconds
```

**Stop the application:** press `Ctrl + C` in the terminal.

---

## 5. Login Example

Once the app is running, obtain a JWT token by logging in.

**Using PowerShell (Invoke-RestMethod):**

```powershell
$response = Invoke-RestMethod -Uri "http://localhost:8080/auth/login" `
  -Method POST `
  -ContentType "application/json" `
  -Body '{"username": "admin", "password": "password"}'

$response
```

Expected response:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "type": "Bearer",
  "id": 1,
  "username": "admin",
  "email": "admin@example.com",
  "role": "ADMIN"
}
```

**Save the token to a variable for reuse:**

```powershell
$token = $response.token
```

---

## 6. JWT Usage Example

Pass the token in the `Authorization` header on every subsequent request.

**Get current user (`/auth/me`):**

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/auth/me" `
  -Method GET `
  -Headers @{ Authorization = "Bearer $token" }
```

**Create a project:**

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/projects" `
  -Method POST `
  -ContentType "application/json" `
  -Headers @{ Authorization = "Bearer $token" } `
  -Body '{"name": "My Project", "description": "First project", "ownerId": 1}'
```

**Create a ticket:**

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/tickets" `
  -Method POST `
  -ContentType "application/json" `
  -Headers @{ Authorization = "Bearer $token" } `
  -Body '{"title": "Fix login bug", "status": "TODO", "priority": "HIGH", "type": "BUG", "projectId": 1}'
```

**Update ticket status:**

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/tickets/1" `
  -Method PUT `
  -ContentType "application/json" `
  -Headers @{ Authorization = "Bearer $token" } `
  -Body '{"status": "IN_PROGRESS", "version": 0}'
```

**Logout (revoke token):**

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/auth/logout" `
  -Method POST `
  -Headers @{ Authorization = "Bearer $token" }
```

After logout, using the same token returns `401 Unauthorized`.

---

## 7. Running Tests

Tests use an in-memory H2 database — no Docker or PostgreSQL required.

**Run all tests:**

```powershell
.\mvnw.cmd clean test
```

**Run only the TicketService unit tests:**

```powershell
.\mvnw.cmd test -Dtest=TicketServiceTest
```

**Expected output on success:**

```
[INFO] Tests run: 16, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Test reports are saved to `target\surefire-reports\` after each run.

---

## 8. Troubleshooting

### `docker compose up` fails — port 5432 already in use

Another process is using PostgreSQL's port. Find and stop it:

```powershell
netstat -ano | findstr :5432
```

Note the PID in the last column, then:

```powershell
taskkill /PID <pid> /F
```

---

### `.\mvnw.cmd` is not recognized

You are not in the project directory. Navigate to it first:

```powershell
cd c:\Users\aymn-\Downloads\tdp2026-homework\TDP2026HW\issueflow-java
```

---

### App starts but returns `401` on every request

You are not sending the token. Log in first (`/auth/login`), then include the token:

```
Authorization: Bearer <token>
```

---

### App fails to start — `Could not resolve placeholder 'app.jwt.secret'`

The `src/main/resources/application.yaml` is missing the JWT block. Verify it contains:

```yaml
app:
  jwt:
    secret: 404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970
    expiration-ms: 86400000
```

---

### `docker exec` seed command fails — `relation "users" does not exist`

The app has not run yet so Hibernate has not created the tables. Start the app first with `.\mvnw.cmd spring-boot:run`, wait for the startup message, then run the seed command.

---

### Build fails — `BUILD FAILURE` during `clean test`

Check which test failed:

```powershell
.\mvnw.cmd clean test 2>&1 | Select-String "(FAIL|ERROR|Caused by)"
```

If the failure is in `IssueFlowApplicationTests`, verify that `src\test\resources\application.yaml` contains the `app.jwt` block (same as above).
