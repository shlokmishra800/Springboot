package net.engineeringDigest.journal.app.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import net.engineeringDigest.journal.app.scheduler.UserScheduler;

@SpringBootTest
public class UserSchedulerTest {
  
    @Autowired
    private UserScheduler userScheduler;

    @Test
    public void testFetchUsersAndSendSaMail(){
        userScheduler.fetchUserAndSendSaMail();
    }
}
