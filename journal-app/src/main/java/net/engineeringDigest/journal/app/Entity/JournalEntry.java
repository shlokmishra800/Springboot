package net.engineeringDigest.journal.app.Entity;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.NoArgsConstructor;
import com.mongodb.lang.NonNull;
import lombok.Data;

import java.time.LocalDateTime;
import net.engineeringDigest.journal.app.enums.Sentiment;


@Document(collection = "journal_entries")
@Data
@NoArgsConstructor
public class JournalEntry {
    @Id
    private ObjectId id;


    private String title;
@NonNull
    private String content;
private LocalDateTime date;
private Sentiment sentiment;
}
