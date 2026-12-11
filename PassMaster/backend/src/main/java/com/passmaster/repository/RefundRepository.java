package com.passmaster.repository;

import com.passmaster.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, Long> {
    List<Refund> findByUserIdOrderByRequestedAtDesc(Long userId);
    Optional<Refund> findByBookingId(Long bookingId);
    List<Refund> findAllByOrderByRequestedAtDesc();
}

