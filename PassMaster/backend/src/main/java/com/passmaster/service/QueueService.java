package com.passmaster.service;

import com.passmaster.entity.QueueEntry;
import com.passmaster.repository.QueueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class QueueService {

    private final QueueRepository queueRepository;

    public Map<String, Object> joinOrCheckQueue(Long eventId, Long userId) {
        Optional<QueueEntry> existing = queueRepository.findFirstByEventIdAndUserIdOrderByJoinedAtDesc(eventId, userId);
        QueueEntry entry;
        if (existing.isPresent() && !"EXPIRED".equals(existing.get().getStatus())) {
            entry = existing.get();
            if ("WAITING".equals(entry.getStatus())
                    && Duration.between(entry.getJoinedAt(), LocalDateTime.now()).getSeconds() >= 8) {
                entry.setStatus("ACTIVE");
                entry.setExpiresAt(LocalDateTime.now().plusMinutes(10));
                entry = queueRepository.save(entry);
            }
        } else {
            int nextPos = (int) queueRepository.countByEventId(eventId) + 1;
            entry = queueRepository.save(QueueEntry.builder()
                    .eventId(eventId)
                    .userId(userId)
                    .position(nextPos)
                    .status("WAITING")
                    .joinedAt(LocalDateTime.now())
                    .build());
        }

        long elapsedSec = Duration.between(entry.getJoinedAt(), LocalDateTime.now()).getSeconds();
        long estWaitSec = "ACTIVE".equals(entry.getStatus()) ? 0 : Math.max(0, 8 - elapsedSec);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", entry.getId());
        res.put("eventId", eventId);
        res.put("position", "ACTIVE".equals(entry.getStatus()) ? 0 : entry.getPosition());
        res.put("status", entry.getStatus());
        res.put("estimatedWaitSeconds", estWaitSec);
        res.put("bookingAccessGranted", "ACTIVE".equals(entry.getStatus()));
        return res;
    }
}

