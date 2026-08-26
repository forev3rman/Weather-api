# Weather API

A Spring Boot REST API that fetches weather data from Visual Crossing's
3rd-party API, caches results in Redis with a 12-hour expiration, and
returns them to the client. Built to practice working with external APIs,
caching, environment-based configuration, and rate limiting.

```
Weather App UI <--> Weather API <--1. Check cache--> Redis Cache
                          |      <--2. Cache response--
                          |--3. Request Weather API--> 3rd Party Weather Service
                          <--4. Weather API Response--
                          --5. Save Cached Results-->  Redis Cache
```

## Features

- `GET /weather/{city}` - fetch current weather for a city
- Redis caching (12-hour TTL) - repeated requests for the same city skip
  the external API call entirely
- Graceful degradation - if Redis is unavailable, the app still works,
  it just skips caching rather than failing the request
- Externalized configuration - API key and Redis connection details are
  never hardcoded (well - almost never, see note below)
- Centralized error handling - invalid cities (404), upstream failures
  (503), and unexpected errors (500) all return clean, consistent JSON
- Per-IP rate limiting (token bucket algorithm via Bucket4j) - configurable
  via `application.properties`, defaults to 20 requests/minute per IP

## Tech Stack

- Java 21
- Spring Boot 4.1 (Spring Web/MVC, Spring Data Redis)
- Jackson 3 (`tools.jackson.*`) for JSON - Spring Boot 4's default, a
  breaking change from Jackson 2's `com.fasterxml.jackson.*` package
- Bucket4j (`com.bucket4j:bucket4j_jdk17-core`) for rate limiting
- Redis (run locally via Docker) for caching
- Visual Crossing Timeline API as the 3rd-party weather source
- Maven

## Project Structure

```
weather-api/
├── src/main/java/kevweather/
│   ├── WeatherApiApplication.java
│   ├── controller/
│   │   └── WeatherController.java      # GET /weather/{city}
│   ├── service/
│   │   └── WeatherService.java         # orchestrates cache-check -> API call -> cache-save
│   ├── client/
│   │   ├── VisualCrossingClient.java   # calls the 3rd-party API
│   │   ├── VisualCrossingApiResponse.java
│   │   └── VisualCrossingDay.java
│   ├── cache/
│   │   └── WeatherCacheService.java    # Redis get/set logic
│   ├── dto/
│   │   └── WeatherResponse.java
│   ├── exception/
│   │   ├── CityNotFoundException.java
│   │   ├── WeatherServiceException.java
│   │   └── GlobalExceptionHandler.java # @RestControllerAdvice - turns exceptions into JSON responses
│   └── config/
│       └── RateLimitFilter.java        # per-IP rate limiting
├── src/main/resources/
│   └── application.properties
└── README.md
```

## Setup

### 1. Prerequisites
- Java 21 (JDK)
- Maven (or use the included `mvnw`/`mvnw.cmd` wrapper - no separate install needed)
- Docker (for running Redis locally)
- A free Visual Crossing API key: https://www.visualcrossing.com/weather-api

### 2. Start Redis

```bash
docker run -d --name redis-weather -p 6379:6379 redis
```

Check it's running: `docker ps`

### 3. Configure `application.properties`

```properties
spring.application.name=weather-api

weather.api.base-url=https://weather.visualcrossing.com/VisualCrossingWebServices/rest/services/timeline
weather.api.key=${VISUAL_CROSSING_API_KEY}

spring.data.redis.host=localhost
spring.data.redis.port=6379

rate-limit.capacity=20
rate-limit.refill-minutes=1

server.port=8081
```

The `${VISUAL_CROSSING_API_KEY}` syntax tells Spring Boot to read this
value from an environment variable at startup, rather than from a
hardcoded value in this file - so the real key never ends up in source
control.

**Set the environment variable (Windows):**
```powershell
setx VISUAL_CROSSING_API_KEY "your_actual_api_key_here"
```
`setx` sets it permanently at the user level, but only takes effect in
*new* terminal sessions - close and reopen your terminal (and IDE) after
running it. Verify it worked with:
```powershell
echo $env:VISUAL_CROSSING_API_KEY
```

**macOS/Linux equivalent** (add to `~/.zshrc`, `~/.bashrc`, or similar):
```bash
export VISUAL_CROSSING_API_KEY="your_actual_api_key_here"
```

### 4. Build and run

```bash
.\mvnw.cmd clean install -U
.\mvnw.cmd spring-boot:run
```

The app starts on `http://localhost:8081` (or whatever `server.port` you configured).

## Usage

```bash
curl http://localhost:8081/weather/London
```

Example response (fresh, not cached):
```json
{
  "city": "London, England, United Kingdom",
  "temperature": 21.5,
  "conditions": "Partly Cloudy",
  "description": "Partly cloudy throughout the day.",
  "retrievedAt": "2026-08-14T00:00:04.386008200Z",
  "fromCache": false
}
```

Requesting the same city again within 12 hours returns the cached copy,
skipping the external API call:
```json
{
  ...
  "fromCache": true
}
```

## Error Responses

| Situation | Status | Example |
|---|---|---|
| City not recognized | 404 | `{"status":404,"error":"Not Found","message":"City not found: 'xyz'"}` |
| Upstream API failure / unreachable | 503 | `{"status":503,"error":"Service Unavailable","message":"..."}` |
| Rate limit exceeded | 429 | `{"status":429,"error":"Too Many Requests","message":"..."}` |
| Unexpected error | 500 | `{"status":500,"error":"Internal Server Error","message":"An unexpected error occurred..."}` |

## Design Notes

- **Cache-down resilience**: `WeatherCacheService` catches connection
  failures around the actual Redis calls (not just JSON parsing errors),
  so a Redis outage degrades to "no caching" rather than crashing every
  request. Caching is an optimization, not a hard dependency.
- **Jackson 3 migration**: Spring Boot 4 ships with Jackson 3, which
  renamed its core packages from `com.fasterxml.jackson.*` to
  `tools.jackson.*` (only `jackson-annotations` kept the old package name
  for backward compatibility). `JsonProcessingException` was also renamed
  to `JacksonException` and became an unchecked exception. This tripped
  us up during development - worth knowing if you're following
  older Jackson 2 tutorials/Stack Overflow answers against a Spring Boot
  4 project.
- **`days[0]` as "current weather"**: Visual Crossing's Timeline API
  returns a multi-day forecast by default; we use the first day's data
  as a stand-in for "current conditions" rather than requesting a
  separate current-conditions endpoint, to keep the integration simple.
- **In-memory rate limiting**: buckets are stored in a `ConcurrentHashMap`
  per running instance. Fine for a single-instance deployment; a
  multi-instance setup would need a shared store (Bucket4j supports
  Redis-backed buckets via `bucket4j_jdk17-redis-common` for that case).

## Known Limitations

- Rate limit buckets reset if the app restarts (in-memory, not persisted).
- No authentication/API key required to call this API itself - anyone
  who can reach it can use it, subject only to the rate limiter.
- Visual Crossing's free tier caps at 1,000 records/day - caching helps
  a lot here, but heavy traffic on many distinct cities could still hit
  that ceiling.
