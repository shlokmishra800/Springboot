package com.passmaster.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "ticket_tiers")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TicketTier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false)
    private String name; // Silver, Gold, Platinum, VIP

    @Column(nullable = false)
    private double price;

    private String perks;
    private int totalSeats;
    private int availableSeats;
}

