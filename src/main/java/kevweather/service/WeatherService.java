package kevweather.service;

import kevweather.cache.WeatherCacheService;
import kevweather.client.VisualCrossingApiResponse;
import kevweather.client.VisualCrossingClient;
import kevweather.client.VisualCrossingDay;
import kevweather.dto.WeatherResponse;
import kevweather.exception.WeatherServiceException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class WeatherService {

    private final VisualCrossingClient visualCrossingClient;
    private final WeatherCacheService cacheService;

    public WeatherService(VisualCrossingClient visualCrossingClient, WeatherCacheService cacheService) {
        this.visualCrossingClient = visualCrossingClient;
        this.cacheService = cacheService;
    }

    public WeatherResponse getWeather(String city) {
        // 1. Check cache first
        Optional<WeatherResponse> cached = cacheService.get(city);
        if (cached.isPresent()) {
            WeatherResponse response = cached.get();
            response.setFromCache(true);
            return response;
        }

        // 2. Cache miss - call the real API
        VisualCrossingApiResponse apiResponse = visualCrossingClient.fetchWeather(city);
        WeatherResponse response = mapToWeatherResponse(apiResponse, city);

        // 3. Save to cache for next time
        cacheService.save(city, response);

        return response;
    }

    private WeatherResponse mapToWeatherResponse(VisualCrossingApiResponse apiResponse, String requestedCity) {
        List<VisualCrossingDay> days = apiResponse.getDays();

        if (days == null || days.isEmpty()) {
            throw new WeatherServiceException(
                    "Visual Crossing returned no weather data for '" + requestedCity + "'", null);
        }

        VisualCrossingDay today = days.get(0);

        String resolvedCity = (apiResponse.getResolvedAddress() != null)
                ? apiResponse.getResolvedAddress()
                : requestedCity;

        return new WeatherResponse(
                resolvedCity,
                today.getTemp(),
                today.getConditions(),
                today.getDescription(),
                Instant.now(),
                false
        );
    }
}