package net.engineeringDigest.journal.app.cache;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import net.engineeringDigest.journal.app.Entity.ConfigJournalAppEntity;
import net.engineeringDigest.journal.app.repository.ConfigJournalAppRepository;

@Component
public class AppCache {
    public enum keys{
        WEATHER_API
    }    

    @Autowired
    private ConfigJournalAppRepository configJournalAppRepository;

    public Map<String , String> appCache;
    
    @PostConstruct
    public void init(){
        appCache =  new HashMap<>();

        List<ConfigJournalAppEntity> all = configJournalAppRepository.findAll();
        for(ConfigJournalAppEntity configJournalAppEntity : all){
            appCache.put(configJournalAppEntity.getKey() , configJournalAppEntity.getValue());
        }
    }
}
