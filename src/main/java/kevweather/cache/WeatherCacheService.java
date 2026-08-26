package kevweather.cache;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import kevweather.dto.WeatherResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * Owns all interaction with Redis for weather caching. WeatherService
 * doesn't know or care that this is Redis specifically - it just asks
 * "do you have this city cached?" and "please cache this result".
 */
@Component
public class WeatherCacheService {

    // Cache entries expire after 12 hours, per the project spec.
    private static final Duration CACHE_TTL = Duration.ofHours(12);
    private static final String KEY_PREFIX = "weather:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public WeatherCacheService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * Looks up a cached weather response for the given city (case-insensitive
     * key). Returns empty if there's no cache entry, it expired, or the
     * cached value can't be parsed for some reason.
     */
    public Optional<WeatherResponse> get(String city) {
        String key = buildKey(city);

        String json;
        try {
            json = redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            // Redis is unreachable/down - treat this as a cache miss rather
            // than failing the whole request. The app should still work,
            // just without caching, if Redis is temporarily unavailable.
            return Optional.empty();
        }

        if (json == null) {
            return Optional.empty();
        }

        try {
            WeatherResponse cached = objectMapper.readValue(json, WeatherResponse.class);
            return Optional.of(cached);
        } catch (JacksonException e) {
            // Corrupted cache entry - treat it as a miss rather than failing
            // the whole request.
            return Optional.empty();
        }
    }   

    /** Saves a weather response to the cache with our standard 12-hour TTL. */
    public void save(String city, WeatherResponse response) {
        String key = buildKey(city);
        try {
            String json = objectMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(key, json, CACHE_TTL);
        } catch (Exception e) {
            // If Redis is down (or serialization fails for some reason),
            // just skip caching - not worth failing the whole request
            // over a cache-write problem.
        }
    }

    private String buildKey(String city) {
        return KEY_PREFIX + city.trim().toLowerCase();
    }
}