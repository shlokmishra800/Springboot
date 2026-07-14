package net.engineeringDigest.journal.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;  
import org.springframework.boot.test.context.SpringBootTest;

import net.engineeringDigest.journal.app.Entity.User;
import net.engineeringDigest.journal.app.repository.UserRepository;
import net.engineeringDigest.journal.app.service.WeatherService;
import net.engineeringDigest.journal.app.api_respinse.WeatherResponse;

@SpringBootTest
class JournalAppApplicationTests {

    @Autowired
    private UserRepository userRepository;   // fixed variable name + semicolon

    @Autowired
    private WeatherService weatherService;

    @Test
    void testWeatherService() {
        WeatherResponse response = weatherService.getWeather("Kanpur");
        assertNotNull(response, "Weather response should not be null");
        assertNotNull(response.getMain(), "Main weather block should not be null");
        System.out.println("Feels like temp for Kanpur: " + response.getMain().getFeelsLike());
    }

    @Test
    void testFindByUserName() {
        User user = userRepository.findByUserName("ram");  
        assertNotNull(user, "User should be found in the database");
    }

    @ParameterizedTest
    @CsvSource({
        "1,1,2",
        "2,10,12",      // parameterized test
        "3,3,6"         // corrected expected value (3+3=6, not 9)
    })
    void testAddition(int a, int b, int expected) {
        assertEquals(expected, a + b);
    }
}
