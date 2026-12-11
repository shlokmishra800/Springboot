package com.passmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String bookingCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    private String tierName;
    private String seatLabels;
    private String seatIds;
    private int quantity;

    private double ticketSubtotal;
    private double convenienceFee;
    private double discountAmount;
    private String promoCodeUsed;
    private double totalAmount;

    @Column(nullable = false)
    private String status; // PENDING_PAYMENT, CONFIRMED, CANCELLED, TRANSFERRED, RESOLD

    private boolean checkedIn = false;
    private LocalDateTime checkedInAt;

    @Column(unique = true)
    private String qrToken;

    private boolean groupBooking = false;
    private boolean splitEnabled = false;

    @Column(columnDefinition = "TEXT")
    private String splitSharesJson;

    private LocalDateTime createdAt = LocalDateTime.now();
}

