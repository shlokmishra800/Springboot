package com.passmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "refunds")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Refund {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    private Long userId;
    private double originalAmount;
    private double cancellationFee;
    private double refundAmount;
    private String status; // REQUESTED, PROCESSING, PROCESSED, REJECTED
    private String reason;
    private LocalDateTime requestedAt = LocalDateTime.now();
    private LocalDateTime processedAt;
}

