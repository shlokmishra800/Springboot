package net.engineeringDigest.journal.app.scheduler;

import net.engineeringDigest.journal.app.Entity.JournalEntry;
import net.engineeringDigest.journal.app.Entity.User;
import net.engineeringDigest.journal.app.cache.AppCache;
import net.engineeringDigest.journal.app.repository.UserRepositoryImpl;
import net.engineeringDigest.journal.app.service.EmailService;
import net.engineeringDigest.journal.app.service.SentimentAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.engineeringDigest.journal.app.enums.Sentiment;

@Component
public class UserScheduler {
    
    @Autowired
    private EmailService emailService;

    @Autowired
    private UserRepositoryImpl userRepository;

    @Autowired
    private SentimentAnalysisService sentimentAnalysisService;

    @Autowired 
    private AppCache appCache;

    @Scheduled(cron = "0 0 9 * * SUN")
    public void fetchUserAndSendSaMail(){
        List<User> users = userRepository.getUserForSA();
        for(User user : users){
            List<JournalEntry> journalEntries = user.getJournalEntries();
            List<Sentiment> sentiments = journalEntries.stream()
                .filter(x -> x.getDate() != null && x.getDate().isAfter(LocalDateTime.now().minus(7, ChronoUnit.DAYS)))
                .map(x -> x.getSentiment())
                .collect(Collectors.toList());
            Map<Sentiment, Integer> sentimentCounts = new HashMap<>();
            for (Sentiment sentiment : sentiments) {
                if (sentiment != null) {
                    sentimentCounts.put(sentiment, sentimentCounts.getOrDefault(sentiment, 0) + 1);
                }
            }
            Sentiment mostFrequentSentiment = null;
            int maxCount = 0;
            for (Map.Entry<Sentiment, Integer> entry : sentimentCounts.entrySet()) {
                if (entry.getValue() > maxCount) {
                    maxCount = entry.getValue();
                    mostFrequentSentiment = entry.getKey();
                }
            }

            List<String> filteredEntries = journalEntries.stream()
                .filter(x -> x.getDate() != null && x.getDate().isAfter(LocalDateTime.now().minus(7, ChronoUnit.DAYS)))
                .map(x -> x.getContent())
                .collect(Collectors.toList());

            String entry = String.join(" ", filteredEntries);
            String sentiment = sentimentAnalysisService.getSentiment(entry);
            
            String emailBody = mostFrequentSentiment != null ? mostFrequentSentiment.toString() : sentiment;
            if (emailBody != null && !emailBody.isEmpty()) {
                emailService.sendEmail(user.getEmail(), "sentiment for laest 7 days ", emailBody);
            }
        }
    }

    @Scheduled(cron = "0 0/10 * ? * *")
    public void clearAppCache(){
        appCache.init();
    }
}
