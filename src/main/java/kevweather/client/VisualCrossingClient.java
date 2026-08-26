package kevweather.client;

import kevweather.exception.CityNotFoundException;
import kevweather.exception.WeatherServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class VisualCrossingClient {

    private final RestClient restClient;
    private final String apiKey;

    public VisualCrossingClient(
            @Value("${weather.api.base-url}") String baseUrl,
            @Value("${weather.api.key}") String apiKey) {
        this.apiKey = apiKey;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public VisualCrossingApiResponse fetchWeather(String city) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/{city}")
                            .queryParam("unitGroup", "metric")
                            .queryParam("key", apiKey)
                            .queryParam("contentType", "json")
                            .build(city))
                    .retrieve()
                    .body(VisualCrossingApiResponse.class);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 400) {
                throw new CityNotFoundException(city);
            }
            throw new WeatherServiceException(
                    "Visual Crossing API returned an error: " + e.getStatusCode(), e);
        } catch (Exception e) {
            throw new WeatherServiceException(
                    "Could not reach the weather service: " + e.getMessage(), e);
        }
    }
}