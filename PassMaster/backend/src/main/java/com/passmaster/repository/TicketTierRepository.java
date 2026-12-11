package com.passmaster.repository;

import com.passmaster.entity.TicketTier;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TicketTierRepository extends JpaRepository<TicketTier, Long> {
    List<TicketTier> findByEventId(Long eventId);
}

