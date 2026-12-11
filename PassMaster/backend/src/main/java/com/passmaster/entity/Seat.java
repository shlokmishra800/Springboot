package com.passmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "seats")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Seat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tier_id", nullable = false)
    private TicketTier tier;

    @Column(nullable = false)
    private String seatLabel; // e.g. S-A1, G-B3

    private String rowLabel;
    private int seatNumber;

    @Column(nullable = false)
    private String status; // AVAILABLE, LOCKED, BOOKED

    private Long lockedByUserId;
    private LocalDateTime lockExpiresAt;
}

