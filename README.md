# Quiet Pages Journal Servlet

This project is a simple journal application built with:

- Java 21
- Jakarta Servlets
- MariaDB for local development
- Google Cloud SQL for optional cloud deployment
- Plain HTML, CSS, and vanilla JavaScript
- Session-based login with `HttpSession`

## What it does

- Create accounts
- Sign in and sign out
- Save journal entries
- Show journal previews 4 per page
- Move through pages with Previous and Next buttons
- Open one journal entry on its own full reading page

## Project shape

- `src/main/java/.../dao`: small JDBC classes
- `src/main/java/.../security`: password hashing and session helpers
- `src/main/java/.../web`: servlet endpoints
- `src/main/webapp`: static frontend files
- `sql/schema.sql`: local MariaDB schema
- `compose.yaml`: two local services, app + MariaDB
- `Dockerfile`: servlet app container
- `cloud/`: optional Cloud Run database init support

## Main endpoints

- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/me`
- `GET /api/journals?page=1&pageSize=4`
- `POST /api/journals`
- `GET /api/journals/{id}`

## Local environment variables

```powershell
$env:JOURNAL_DB_URL="jdbc:mariadb://localhost:3306/journal_app"
$env:JOURNAL_DB_NAME="journal_app"
$env:JOURNAL_DB_USER="journal_user"
$env:JOURNAL_DB_PASSWORD="journal_password"
```

If `JOURNAL_CLOUD_SQL_INSTANCE` is set, the app switches from the local MariaDB JDBC URL to a Google Cloud SQL connection automatically.

## Cloud SQL environment variables

```powershell
$env:JOURNAL_CLOUD_SQL_INSTANCE="your-project:your-region:your-instance"
$env:JOURNAL_DB_NAME="journal_app"
$env:JOURNAL_DB_USER="your_db_user"
$env:JOURNAL_DB_PASSWORD="your_db_password"
```

Optional:

```powershell
$env:JOURNAL_CLOUD_SQL_IP_TYPES="PUBLIC"
```

Notes:

1. Local Docker Compose still uses MariaDB.
2. The Cloud SQL path uses Google Cloud SQL for MySQL because Cloud SQL does not offer managed MariaDB.
3. The app chooses Cloud SQL only when `JOURNAL_CLOUD_SQL_INSTANCE` is present; otherwise it uses `JOURNAL_DB_URL`.

## Run with Docker Compose

This project is set up as two services:

1. `app` on port `8080`
2. `mariadb` on port `3306`

From the project root:

```powershell
docker compose up --build
```

Then open:

```text
http://localhost:8080/
```

## Build manually

```powershell
mvn -B "-Dmaven.repo.local=.m2repo" clean package
```

That creates:

```text
target/journal-servlet.war
```

## Database tables

The schema uses two tables:

1. `customers`
2. `journal_entries`
