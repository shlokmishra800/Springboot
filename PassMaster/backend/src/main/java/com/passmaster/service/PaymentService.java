package com.passmaster.service;

import com.passmaster.entity.*;
import com.passmaster.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PaymentService {

    @Value("${app.razorpay.key-id:}")
    private String razorpayKeyId;

    @Value("${app.razorpay.key-secret:}")
    private String razorpayKeySecret;

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final SeatRepository seatRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final FraudAlertRepository fraudAlertRepository;
    private final BookingService bookingService;
    private final NotificationService notificationService;

    @SuppressWarnings("unchecked")
    @Transactional
    public Map<String, Object> createOrder(Long bookingId, String method, User user) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        if (!booking.getUser().getId().equals(user.getId())) throw new SecurityException("Unauthorized.");
        if (!"PENDING_PAYMENT".equals(booking.getStatus())) {
            throw new IllegalStateException("Booking is not awaiting payment.");
        }

        String gateway = "RAZORPAY_SANDBOX";
        String orderId = "order_pm_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        long amountPaise = Math.round(booking.getTotalAmount() * 100);

        if (razorpayKeyId != null && !razorpayKeyId.isBlank() && razorpayKeySecret != null && !razorpayKeySecret.isBlank()) {
            try {
                RestTemplate rt = new RestTemplate();
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.setBasicAuth(razorpayKeyId, razorpayKeySecret);
                Map<String, Object> body = Map.of(
                        "amount", amountPaise,
                        "currency", "INR",
                        "receipt", booking.getBookingCode()
                );
                ResponseEntity<Map> res = rt.postForEntity("https://api.razorpay.com/v1/orders", new HttpEntity<>(body, headers), Map.class);
                if (res.getBody() != null && res.getBody().get("id") != null) {
                    orderId = res.getBody().get("id").toString();
                    gateway = "RAZORPAY";
                }
            } catch (Exception ignored) {
                // Fallback to sandbox if network/keys fail
            }
        }

        Payment payment = paymentRepository.save(Payment.builder()
                .booking(booking)
                .userId(user.getId())
                .amount(booking.getTotalAmount())
                .method(method == null || method.isBlank() ? "UPI" : method.toUpperCase())
                .gateway(gateway)
                .razorpayOrderId(orderId)
                .status("CREATED")
                .createdAt(LocalDateTime.now())
                .build());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("paymentId", payment.getId());
        res.put("orderId", orderId);
        res.put("amount", booking.getTotalAmount());
        res.put("amountPaise", amountPaise);
        res.put("currency", "INR");
        res.put("gateway", gateway);
        res.put("keyId", razorpayKeyId.isBlank() ? "rzp_test_passmaster_sandbox" : razorpayKeyId);
        res.put("bookingCode", booking.getBookingCode());
        return res;
    }

    @Transactional
    public Map<String, Object> verifyOrCompletePayment(Map<String, Object> req, User user) {
        String orderId = String.valueOf(req.get("orderId"));
        String rzpPaymentId = req.get("razorpayPaymentId") != null
                ? String.valueOf(req.get("razorpayPaymentId"))
                : "pay_pm_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String signature = req.get("razorpaySignature") != null ? String.valueOf(req.get("razorpaySignature")) : "";
        boolean simulateFail = Boolean.TRUE.equals(req.get("simulateFailure"));

        Payment payment = paymentRepository.findByRazorpayOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Payment order not found."));
        Booking booking = payment.getBooking();
        if (!booking.getUser().getId().equals(user.getId())) throw new SecurityException("Unauthorized.");

        if (simulateFail) {
            payment.setStatus("FAILED");
            payment.setFailureReason("Simulated payment gateway decline");
            paymentRepository.save(payment);

            booking.setStatus("CANCELLED");
            bookingRepository.save(booking);
            bookingService.releaseBookingSeats(booking);

            long failedCount = paymentRepository.countByUserIdAndStatus(user.getId(), "FAILED");
            if (failedCount >= 3) {
                fraudAlertRepository.save(FraudAlert.builder()
                        .userId(user.getId())
                        .userEmail(user.getEmail())
                        .reason("Multiple failed payment attempts (" + failedCount + ")")
                        .severity("HIGH")
                        .resolved(false)
                        .createdAt(LocalDateTime.now())
                        .build());
            }

            notificationService.notifyUser(user.getId(), "Payment Failed",
                    "Payment for " + booking.getBookingCode() + " failed. Reserved seats have been released.", "PAYMENT");
            throw new IllegalStateException("Payment failed. Your reserved seats were released.");
        }

        if ("RAZORPAY".equals(payment.getGateway()) && !razorpayKeySecret.isBlank()) {
            String expected = hmacSha256(orderId + "|" + rzpPaymentId, razorpayKeySecret);
            if (!expected.equals(signature)) {
                payment.setStatus("FAILED");
                payment.setFailureReason("Signature mismatch");
                paymentRepository.save(payment);
                throw new SecurityException("Invalid Razorpay payment signature.");
            }
        }

        payment.setRazorpayPaymentId(rzpPaymentId);
        payment.setRazorpaySignature(signature.isBlank() ? "sandbox_verified" : signature);
        payment.setStatus("SUCCESS");
        paymentRepository.save(payment);

        booking.setStatus("CONFIRMED");
        bookingRepository.save(booking);

        if (booking.getSeatIds() != null) {
            for (String idStr : booking.getSeatIds().split(",")) {
                try {
                    seatRepository.findById(Long.parseLong(idStr.trim())).ifPresent(s -> {
                        s.setStatus("BOOKED");
                        s.setLockedByUserId(user.getId());
                        s.setLockExpiresAt(null);
                        seatRepository.save(s);
                    });
                } catch (NumberFormatException ignored) {}
            }
        }
        bookingService.syncTierAvailability(booking.getEvent().getId());

        Event ev = booking.getEvent();
        ev.setPopularityScore(Math.min(100, ev.getPopularityScore() + 3));
        eventRepository.save(ev);

        User owner = booking.getUser();
        owner.setRewardPoints(owner.getRewardPoints() + (int) Math.max(10, booking.getTotalAmount() / 50));
        userRepository.save(owner);

        notificationService.notifyUser(user.getId(), "Booking Confirmed!",
                "Payment of ₹" + Math.round(booking.getTotalAmount()) + " succeeded! Ticket " + booking.getBookingCode() + " is ready.",
                "BOOKING");

        return Map.of(
                "status", "SUCCESS",
                "paymentId", rzpPaymentId,
                "booking", bookingService.toBookingDto(booking)
        );
    }

    private String hmacSha256(String data, String secret) {
        try {
            Mac sha256 = Mac.getInstance("HmacSHA256");
            sha256.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = sha256.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            return "";
        }
    }
}

