package com.passmaster.repository;

import com.passmaster.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Booking> findByBookingCode(String bookingCode);
    Optional<Booking> findByQrToken(String qrToken);
    long countByUserIdAndStatus(Long userId, String status);
    List<Booking> findAllByOrderByCreatedAtDesc();
}

