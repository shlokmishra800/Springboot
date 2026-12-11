package com.passmaster.repository;

import com.passmaster.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findByEventIdOrderByIdAsc(Long eventId);
    List<Seat> findByTierIdOrderByIdAsc(Long tierId);
    List<Seat> findByStatusAndLockExpiresAtBefore(String status, LocalDateTime now);
    long countByTierIdAndStatus(Long tierId, String status);
}

