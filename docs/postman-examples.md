# Postman examples

Base URL:

http://localhost:8080

## START

POST /api/sessions/events

Body -> raw -> JSON:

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

## UPDATE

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

## STOP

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

## Active sessions

GET /api/sessions/active?page=0&size=20

## Session lookup

GET /api/sessions/192.168.10.5/ABC123

## User history

GET /api/sessions/user/user01
