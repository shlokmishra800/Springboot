package com.passmaster.repository;

import com.passmaster.entity.QueueEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface QueueRepository extends JpaRepository<QueueEntry, Long> {
    Optional<QueueEntry> findFirstByEventIdAndUserIdOrderByJoinedAtDesc(Long eventId, Long userId);
    List<QueueEntry> findByEventIdAndStatusOrderByPositionAsc(Long eventId, String status);
    long countByEventId(Long eventId);
}

