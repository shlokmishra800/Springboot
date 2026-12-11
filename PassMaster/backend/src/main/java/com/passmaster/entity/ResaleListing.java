package com.passmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "resale_listings")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ResaleListing {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    private Long sellerUserId;
    private String sellerName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    private String seatLabels;
    private String tierName;
    private double originalPrice;
    private double resalePrice;
    private String status; // LISTED, SOLD, CANCELLED
    private Long buyerUserId;
    private LocalDateTime createdAt = LocalDateTime.now();
}

