package net.engineeringDigest.journal.app.controller;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import lombok.extern.slf4j.Slf4j;
import net.engineeringDigest.journal.app.Entity.User;
import net.engineeringDigest.journal.app.service.UserDetailsServiceImpl;
import net.engineeringDigest.journal.app.service.UserService;

@RestController
@Slf4j
@RequestMapping("/public")
public class PublicController {

    @Autowired
    private UserService userService;
@Autowired
private AuthenticationManager authenticationManager;

@Autowired 
private UserDetailsServiceImpl UserDetailsServiceImpl;

@Autowired
private JwtUtil jwtUtil;

    @GetMapping("/health-check")
    public String HealthCheck(){
        return "OK";
    }

    @PostMapping("/sign-up")
    public void signUp(@RequestBody User user){
        user.setDate(LocalDateTime.now());
        userService.saveNewUser(user);
    }
 @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody User user){
        try {
           authentication.authenticate(
    new UsernamePasswordAuthenticationToken(user.getuserName() , user.getPassword()));  //this line is merforming 2 things , 1st is load by username  , and 2nd is to check them 
 UseDetails userDetails = userDetailServices.loadUserByUserName(user.getUserName());
 String jwt =   jwtUtil.generateToken(userDetails.getUserName());
 return new ResponseEntity<>(jwt , HttpStatus.OK);


        } catch (Exception e) {
log.error("errro occured" , e);
return new ResponseEntity<>("incorrect username and password ",HttpStatus.BAD_REQUEST);
        }

    }

}
