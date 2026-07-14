package net.engineeringDigest.journal.app.service;
import java.util.Arrays;
import java.util.List;  
import java.util.Optional;

import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;
import net.engineeringDigest.journal.app.Entity.User;
import net.engineeringDigest.journal.app.repository.UserRepository;
@Component
@Slf4j
public class UserService {
    
    @Autowired
private UserRepository userRepository;
private static final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();


 public void saveEntry(User user) {
        userRepository.save(user);
    }

    public void saveAdmin(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRoles(Arrays.asList("USER", "ADMIN"));
        userRepository.save(user);
    }

  
     public boolean saveNewUser(User user) {
try {
  user.setPassword(passwordEncoder.encode(user.getPassword()));
                  user.setRoles(Arrays.asList("USER"));
        userRepository.save(user);
        return true;
} catch(Exception e){
    log.error("errror occurs for {} :" ,user.getUserName() ,e);
log.info("hahahahahahaha");
    // logger.warn("hahahahahahaha");
    // logger.debug("hahahahahahaha");
    // logger.trace("hahahahahahaha");
return false;
}
       
    }
    

    public List <User> getAll(){

return userRepository.findAll();
    }

    public Optional<User> findById(ObjectId id ){
        return userRepository.findById(id);
    }
    public void DeleteById(ObjectId id){
        userRepository.deleteById(id);
    }
    public User findByUserName(String username){
        return userRepository.findByUserName(username);
    }
}
