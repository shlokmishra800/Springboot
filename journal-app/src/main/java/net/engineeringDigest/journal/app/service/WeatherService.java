package net.engineeringDigest.journal.app.service;

import net.engineeringDigest.journal.app.api_respinse.WeatherResponse;
import net.engineeringDigest.journal.app.cache.AppCache;
import net.engineeringDigest.journal.app.constants.placeholders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class WeatherService {
     @Value("${weather.api.key}")
     private String apiKey;

     @Autowired 
     private RestTemplate restTemplate;
     
     @Autowired
     private AppCache appCache;

     public WeatherResponse getWeather(String city) {
        try {
            String finalApi = appCache.appCache.get(AppCache.keys.WEATHER_API.toString()).replace(placeholders.CITY, city).replace(placeholders.API_KEY, apiKey);
            ResponseEntity<WeatherResponse> response = restTemplate.exchange(finalApi, HttpMethod.GET, null, WeatherResponse.class);
            return response.getBody();
        } catch (Exception e) {
            System.err.println("Error occurred while fetching weather data: " + e.getMessage());
            return null;
        }
     }
}
