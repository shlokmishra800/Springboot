package net.engineeringDigest.journal.app.repository;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import net.engineeringDigest.journal.app.Entity.User;

@Component
public class UserRepositoryImpl {
    
    @Autowired
    private MongoTemplate mongoTemplate;

    public List<User> getUserForSA(){
        Query query = new Query();
        query.addCriteria(Criteria.where("userName").is("shlok"));
        List<User> user = mongoTemplate.find(query , User.class);
        return user;
    }
}
