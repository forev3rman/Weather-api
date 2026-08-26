package kevweather.dto;

import java.time.Instant;

/**
 * The shape of data we return from our /weather/{city} endpoint.
 * Spring will automatically serialize this to JSON (via Jackson) -
 * no manual JSON code needed, unlike our earlier plain-Java projects.
 */
public class WeatherResponse {

    private String city;
    private double temperature;
    private String conditions;
    private String description;
    private Instant retrievedAt;
    private boolean fromCache;

    // No-args constructor - Jackson needs this to deserialize (not used yet,
    // but good practice, and needed later if we ever read this shape back in)
    public WeatherResponse() {
    }

    public WeatherResponse(String city, double temperature, String conditions,
                            String description, Instant retrievedAt, boolean fromCache) {
        this.city = city;
        this.temperature = temperature;
        this.conditions = conditions;
        this.description = description;
        this.retrievedAt = retrievedAt;
        this.fromCache = fromCache;
    }

    // --- Getters and setters (Jackson needs these to serialize to JSON) ---

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }

    public String getConditions() {
        return conditions;
    }

    public void setConditions(String conditions) {
        this.conditions = conditions;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Instant getRetrievedAt() {
        return retrievedAt;
    }

    public void setRetrievedAt(Instant retrievedAt) {
        this.retrievedAt = retrievedAt;
    }

    public boolean isFromCache() {
        return fromCache;
    }

    public void setFromCache(boolean fromCache) {
        this.fromCache = fromCache;
    }
}