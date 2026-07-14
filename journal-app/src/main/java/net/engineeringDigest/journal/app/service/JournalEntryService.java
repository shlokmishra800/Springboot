package net.engineeringDigest.journal.app.service;
import java.time.LocalDateTime;
import java.util.List;  
import java.util.Optional;

import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import net.engineeringDigest.journal.app.Entity.JournalEntry;
import net.engineeringDigest.journal.app.Entity.User;
import net.engineeringDigest.journal.app.repository.JournalEntryRepository;
@Component
public class JournalEntryService {
    
    @Autowired
    private UserService userService;
    @Autowired
private JournalEntryRepository journalEntryRepository;

private static final Logger logger = LoggerFactory.getLogger(JournalEntryService.class);
@Transactional
 public void saveEntry(JournalEntry journalEntry , String userName) {
    try { 
    User user = userService.findByUserName(userName);
    journalEntry.setDate(LocalDateTime.now());
      JournalEntry saved =   journalEntryRepository.save(journalEntry);
      user.getJournalEntries().add(saved);
      userService.saveEntry(user);
    } catch(Exception e){
        System.out.println(e);
        throw new RuntimeException("an error occur while saving the entry");
    }
    } 
    public JournalEntry saveEntry(JournalEntry journalEntry) {
    return journalEntryRepository.save(journalEntry);
}


    public List <JournalEntry> getAll(){

return journalEntryRepository.findAll();
    }

    public Optional<JournalEntry> findById(ObjectId id ){
        return journalEntryRepository.findById(id);
    }
    @Transactional
    public boolean deleteById(ObjectId id , String userName){
        boolean removed =  false;
        try{ 
        User user = userService.findByUserName(userName);
    removed =   user.getJournalEntries().removeIf(x -> x.getId().equals(id));
      if(removed){
  userService.saveEntry(user);
        journalEntryRepository.deleteById(id);
      }
    } catch (Exception e){
       System.out.println(e);
        throw new RuntimeException("an error occur while deleting the entry"); 
    }
    return removed;
      
    }

//     public List<JournalEntry> findByUserName(String userName){

//     }
 }
