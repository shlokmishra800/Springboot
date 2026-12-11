package com.passmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String title;

    @Column(length = 800)
    private String message;

    private String type; // BOOKING, PAYMENT, REFUND, PRICE_DROP, WEATHER, REMINDER, TRANSFER, SYSTEM
    private boolean isRead = false;
    private LocalDateTime createdAt = LocalDateTime.now();
}

