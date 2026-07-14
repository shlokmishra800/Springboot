package net.engineeringDigest.journal.app.controller;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import net.engineeringDigest.journal.app.Entity.User;
import net.engineeringDigest.journal.app.api_respinse.WeatherResponse;
import net.engineeringDigest.journal.app.repository.UserRepository;
import net.engineeringDigest.journal.app.service.UserService;
import net.engineeringDigest.journal.app.service.WeatherService;



 @RestController
    @RequestMapping("/user")

public class UserController {
@Autowired 
private UserService userService;

@Autowired
private UserRepository userRepository;

@Autowired 
private WeatherService weatherService;


@PutMapping
public ResponseEntity<?> updateUser(@RequestBody User user){
  Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
  String userName = authentication.getName();
  User userInDb = userService.findByUserName(userName);
  if (userInDb != null) {
      userInDb.setUserName(user.getUserName());
      userInDb.setPassword(user.getPassword());
      userService.saveNewUser(userInDb);
      return new ResponseEntity<>(HttpStatus.NO_CONTENT);
  }
  return new ResponseEntity<>(HttpStatus.NOT_FOUND);
}

@DeleteMapping
public ResponseEntity<?>deleteUserById(){
  Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
  userRepository.deleteByUserName(authentication.getName());
    return new ResponseEntity<>(HttpStatus.NO_CONTENT);
}
@GetMapping
public ResponseEntity<?> greeting() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    WeatherResponse weatherResponse = weatherService.getWeather("Kanpur");
    String greeting = "";
    if (weatherResponse != null && weatherResponse.getMain() != null) {
        greeting = ", Weather feels like " + weatherResponse.getMain().getFeelsLike();
    }
    return new ResponseEntity<>("hii " + authentication.getName() + greeting, HttpStatus.OK);
}

}



