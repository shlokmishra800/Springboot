package com.passmaster.repository;

import com.passmaster.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByActiveTrueOrderByEventDateTimeAsc();
    List<Event> findByTrendingTrueAndActiveTrue();
}

