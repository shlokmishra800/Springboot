package com.passmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    private Long userId;
    private double amount;
    private String method; // UPI, CARD, NETBANKING, WALLET
    private String gateway; // RAZORPAY, RAZORPAY_SANDBOX
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String razorpaySignature;
    private String status; // CREATED, SUCCESS, FAILED, REFUNDED
    private String failureReason;
    private LocalDateTime createdAt = LocalDateTime.now();
}

