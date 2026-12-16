# API Rate Limiting with Spring Boot, Redis & JWT

A distributed **Token Bucket** API rate limiter built with **Spring Boot 3**, **Redis (Lua scripting)**, and **JWT authentication**.

## Features

- **Token Bucket Rate Limiting:** Allows bursts up to `5` requests per user/endpoint, refilling `1` token every `12` seconds.
- **Atomic Redis Lua Script:** Prevents race conditions under concurrent requests using `DefaultRedisScript` with `HMGET`, `HSET`, and a `600s` TTL.
- **Per-User & Per-Path Isolation:** Tracks rate limits using `rate:<userId>:<path>` keys.
- **JWT Authentication:** Issues and validates HS256-signed JWTs (`AuthController` + `JwtUtil`), enforcing rate limits per authenticated user in `RateLimitFilter`.
- **Docker Support:** Includes `Dockerfile` and `docker-compose.yml` for running the app and Redis together.
- **Automated Tests:** Unit tests (JUnit 5 + Mockito) and Redis integration tests.

## Tech Stack

- **Java 17** & **Spring Boot 3.2.2**
- **Spring Web** & **Spring Security**
- **Spring Data Redis**
- **JJWT (`0.11.5`)**
- **Redis 7**
- **JUnit 5 & Mockito**

## How It Works

1. **Login (`POST /auth/login`):** Authenticates the user and returns a signed JWT.
2. **Request Filtering (`RateLimitFilter`):** Intercepts incoming requests (skipping `/auth/**`), validates the `Authorization: Bearer <token>` header, and extracts the `userId`.
3. **Rate Limit Check (`RateLimitService`):** Executes an atomic Lua script in Redis:
   - Initializes a bucket with `5` tokens if none exists.
   - Refills `1` token per `12` seconds elapsed (capped at `5`).
   - Consumes `1` token and allows the request, or returns `429 Too Many Requests` when empty.

## Getting Started

### Option 1: Run with Docker Compose
```powershell
docker compose up -d --build
```

### Option 2: Run Locally with Maven
1. Start Redis on `localhost:6379`:
   ```powershell
   docker run -d --name redis-server -p 6379:6379 redis:7-alpine
   ```
2. Run the Spring Boot application:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

## API Endpoints

### 1. Login
`POST http://localhost:8080/auth/login`
```json
{
  "username": "user1",
  "password": "password123"
}
```
Returns:
```json
{
  "token": "<jwt-token>"
}
```

### 2. Test Protected & Rate-Limited Endpoint
`GET http://localhost:8080/test`  
Header: `Authorization: Bearer <jwt-token>`

Returns `200 OK`:
```json
{
  "message": "JWT is valid!",
  "username": "user1",
  "timestamp": "2026-12-16T15:07:06.468Z"
}
```
Sending more than 5 requests within 12 seconds returns **`429 Too Many Requests`**.

## Running Tests

- **Unit tests** (`RateLimitServiceTest`, `RateLimitFilterTest`):
  ```powershell
  .\mvnw.cmd test -Dtest=RateLimitServiceTest,RateLimitFilterTest
  ```
- **Redis integration tests** *(requires Redis running on `localhost:6379`)*:
  ```powershell
  .\mvnw.cmd test -Dtest=RateLimitServiceIntegrationTest
  ```
