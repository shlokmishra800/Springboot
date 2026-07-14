package net.engineeringDigest.journal.app.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.ArrayList;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

import net.engineeringDigest.journal.app.repository.UserRepository;
import net.engineeringDigest.journal.app.Entity.User;

@SpringBootTest   
public class UserDetailsServiceImplTest {

    @Autowired
    private UserDetailsServiceImpl userDetailsServiceImpl;  

    @Mock
    private UserRepository userRepository;

    @BeforeEach
    void setUp(){
MockitoAnnotations.initMocks(this);
    }

    @Test
    void loadUserByUserNameTest() {
        // Mock user object
        User mockUser = new User();
        mockUser.setUserName("ram");
        mockUser.setPassword("rwerwqe");
        mockUser.setRoles(new ArrayList<>());

     
        when(userRepository.findByUserName(ArgumentMatchers.anyString()))
                .thenReturn(mockUser);

  
        UserDetails user = userDetailsServiceImpl.loadUserByUsername("ram");

        // Assertion
        assertNotNull(user, "UserDetails should not be null");
        assertEquals("ram", user.getUsername(), "Username should match");
    }
}
