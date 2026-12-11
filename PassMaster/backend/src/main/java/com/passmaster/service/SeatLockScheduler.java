package com.passmaster.service;

import com.passmaster.entity.Booking;
import com.passmaster.entity.QueueEntry;
import com.passmaster.repository.BookingRepository;
import com.passmaster.repository.QueueRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class SeatLockScheduler {

    private final BookingService bookingService;
    private final QueueRepository queueRepository;
    private final BookingRepository bookingRepository;
    private final NotificationService notificationService;

    @Scheduled(fixedRate = 15000)
    @Transactional
    public void cleanupExpiredLocksAndQueue() {
        bookingService.releaseExpiredLocksNow();

        // Cancel pending bookings older than 6 minutes
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(6);
        List<Booking> all = bookingRepository.findAll();
        for (Booking b : all) {
            if ("PENDING_PAYMENT".equals(b.getStatus()) && b.getCreatedAt().isBefore(cutoff)) {
                b.setStatus("CANCELLED");
                bookingRepository.save(b);
                bookingService.releaseBookingSeats(b);
            }
        }

        // Advance virtual queue entries
        List<QueueEntry> waiting = queueRepository.findAll().stream()
                .filter(q -> "WAITING".equals(q.getStatus()) && q.getJoinedAt().isBefore(LocalDateTime.now().minusSeconds(10)))
                .toList();
        for (QueueEntry q : waiting) {
            q.setStatus("ACTIVE");
            q.setExpiresAt(LocalDateTime.now().plusMinutes(10));
            queueRepository.save(q);
        }
    }

    @Scheduled(fixedRate = 300000)
    public void sendUpcomingEventReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime tomorrow = now.plusHours(24);
        for (Booking b : bookingRepository.findAll()) {
            if ("CONFIRMED".equals(b.getStatus()) && b.getEvent().getEventDateTime() != null) {
                LocalDateTime evt = b.getEvent().getEventDateTime();
                if (evt.isAfter(now) && evt.isBefore(tomorrow)) {
                    // Light reminder check - keep noise low
                    boolean alreadyReminded = notificationService.getUserNotifications(b.getUser().getId()).stream()
                            .anyMatch(n -> "REMINDER".equals(n.getType()) && n.getMessage().contains(b.getBookingCode()));
                    if (!alreadyReminded) {
                        notificationService.notifyUser(b.getUser().getId(), "Upcoming Event Reminder",
                                "Reminder: '" + b.getEvent().getTitle() + "' (" + b.getBookingCode() + ") starts within 24 hours at " + b.getEvent().getVenue(),
                                "REMINDER");
                    }
                }
            }
        }
    }
}

