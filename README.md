# Concurrent Session Management Service

Backend coding assignment implemented with Java, Spring Boot, Maven and PostgreSQL.

## Technology

- Java 17
- Spring Boot 3.5
- Maven
- Spring Data JPA / Hibernate
- PostgreSQL
- JUnit 5

## 1. Database setup

Create PostgreSQL database:

```sql
CREATE DATABASE session_management;
```

Default connection:

```text
Host: localhost
Port: 5432
Database: session_management
Username: postgres
Password: postgres
```

If your PostgreSQL password is different, update:

```text
src/main/resources/application.properties
```

or set:

```text
DB_URL
DB_USERNAME
DB_PASSWORD
```

Hibernate automatically creates/updates the table with:

```text
spring.jpa.hibernate.ddl-auto=update
```

No migration tool is used because migrations were intentionally excluded from this version.

## 2. Build

From the project directory:

```bash
mvn clean test
```

Then:

```bash
mvn spring-boot:run
```

Or build a JAR:

```bash
mvn clean package
java -jar target/concurrent-session-management-1.0.0.jar
```

## 3. APIs

### Process event

```text
POST http://localhost:8080/api/sessions/events
```

START:

```json
{
  "sessionId": "ABC123",
  "username": "user01",
  "nasIp": "192.168.10.5",
  "ipAddress": "10.20.30.40",
  "eventType": "START",
  "eventTime": "2026-08-21T10:30:00"
}
```

UPDATE:

```json
{
  "sessionId": "ABC123",
  "username": "user01",
  "nasIp": "192.168.10.5",
  "ipAddress": "10.20.30.40",
  "eventType": "UPDATE",
  "eventTime": "2026-08-21T10:40:00"
}
```

STOP:

```json
{
  "sessionId": "ABC123",
  "username": "user01",
  "nasIp": "192.168.10.5",
  "ipAddress": "10.20.30.40",
  "eventType": "STOP",
  "eventTime": "2026-08-21T11:00:00"
}
```

### Active sessions

```text
GET http://localhost:8080/api/sessions/active?page=0&size=20
```

### Get session

```text
GET http://localhost:8080/api/sessions/192.168.10.5/ABC123
```

### User history

```text
GET http://localhost:8080/api/sessions/user/user01
```

## 4. Event behavior

### START

- Creates a session.
- `nasIp + sessionId` uniquely identifies the session.
- Duplicate START does not create another row.
- Username is mandatory for START.

### UPDATE

- Existing session is required.
- Updates latest event time.
- Session remains ACTIVE.
- UPDATE for missing session returns 404.
- UPDATE after STOP returns 409.
- Older UPDATE events do not move lastUpdateTime backwards.

### STOP

- Existing session is required.
- Marks the session TERMINATED.
- Stores stopTime.
- Duplicate STOP is safe.

## 5. Concurrency strategy

The application does not use Java `synchronized`.

The database has a unique constraint:

```text
UNIQUE(nas_ip, session_id)
```

Therefore the database is the final authority for session uniqueness.

The event processing service uses:

```java
@Transactional
```

JPA optimistic locking is enabled with:

```java
@Version
private Long version;
```

This allows concurrent modifications to an existing session to be detected.

For simultaneous START requests, one insert wins the unique constraint and duplicate requests load the already-created session.

## 6. Out-of-order events

The chosen behavior is:

```text
UPDATE before START -> 404
STOP before START   -> 404
UPDATE after STOP   -> 409
duplicate START     -> safe/no duplicate
duplicate STOP      -> safe/no duplicate
older UPDATE        -> does not move lastUpdateTime backwards
```

A terminated session is never reopened by UPDATE.

## 7. Database design

The `sessions` table contains:

```text
id
session_id
username
nas_ip
ip_address
status
start_time
last_update_time
stop_time
created_at
updated_at
version
```

Indexes:

- unique `(nas_ip, session_id)`
- `status`
- `username`
- `last_update_time`

These support the required lookup and query APIs.

## 8. Testing

Tests include:

- successful START
- duplicate START
- successful UPDATE
- UPDATE for missing session
- successful STOP
- duplicate STOP
- UPDATE after STOP
- session lookup
- active-session query
- concurrent START

Run:

```bash
mvn test
```

Tests use H2 so PostgreSQL is not required for the test suite.

## 9. Known limitations

- No Git setup.
- No Flyway/Liquibase.
- No Docker.
- No event audit table.
- User history pagination is not implemented.
- No authentication/authorization.

## 10. AI assistance

AI-based development assistance was used while creating the project. The candidate should understand and be able to explain the submitted implementation and design decisions.
