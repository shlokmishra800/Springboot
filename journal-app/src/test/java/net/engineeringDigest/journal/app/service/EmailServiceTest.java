package net.engineeringDigest.journal.app.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class EmailServiceTest {

    @Autowired
    private EmailService emailService;

    @Test
    void testSendMail(){
        emailService.sendEmail("shlokmishra576@gmail.com",
            "testing java mail sender" , "hiii , aap kaise hein ?????"
        );
    }
}

