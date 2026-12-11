package com.passmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "price_alerts")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PriceAlert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    private double targetPrice;
    private boolean triggered = false;
    private LocalDateTime createdAt = LocalDateTime.now();
}

