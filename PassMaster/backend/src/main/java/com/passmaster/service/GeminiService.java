package com.passmaster.service;

import com.passmaster.entity.*;
import com.passmaster.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GeminiService {

    @Value("${app.gemini.api-key:}")
    private String geminiApiKey;

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final EventRepository eventRepository;

    @SuppressWarnings("unchecked")
    public String askSupportBot(String message, User user) {
        String lower = message == null ? "" : message.toLowerCase();
        String userContext = buildUserContext(user);

        // Try Gemini API first if key is configured
        if (geminiApiKey != null && !geminiApiKey.isBlank()) {
            try {
                String prompt = "You are PassMaster Support Assistant for an online ticket booking platform. "
                        + "Answer concisely in 2-4 sentences. Be practical and accurate.\n\n"
                        + "User account & booking summary:\n" + userContext + "\n\n"
                        + "Customer question: " + message;

                RestTemplate rt = new RestTemplate();
                String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + geminiApiKey;

                Map<String, Object> body = Map.of(
                        "contents", List.of(Map.of(
                                "parts", List.of(Map.of("text", prompt))
                        ))
                );
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);

                ResponseEntity<Map> res = rt.postForEntity(url, new HttpEntity<>(body, headers), Map.class);
                if (res.getBody() != null && res.getBody().get("candidates") instanceof List<?> candidates && !candidates.isEmpty()) {
                    Map<?, ?> first = (Map<?, ?>) candidates.get(0);
                    Map<?, ?> content = (Map<?, ?>) first.get("content");
                    List<?> parts = (List<?>) content.get("parts");
                    if (parts != null && !parts.isEmpty()) {
                        Object text = ((Map<?, ?>) parts.get(0)).get("text");
                        if (text != null && !text.toString().isBlank()) {
                            return text.toString().trim();
                        }
                    }
                }
            } catch (Exception ignored) {
                // Fall back to deterministic context-aware response below
            }
        }

        // Smart rule-based fallback using live DB data
        if (lower.contains("where") && lower.contains("ticket")) {
            if (user == null) return "Please log in and open 'My Bookings' from the top bar to view your digital QR tickets and download PDFs.";
            List<Booking> confirmed = bookingRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                    .stream().filter(b -> "CONFIRMED".equals(b.getStatus())).toList();
            if (confirmed.isEmpty()) return "You have no active confirmed tickets right now. Visit 'My Bookings' to check past or cancelled orders.";
            Booking b = confirmed.get(0);
            return "Your latest confirmed ticket is " + b.getBookingCode() + " for '" + b.getEvent().getTitle()
                    + "' (Seats: " + b.getSeatLabels() + "). Open 'My Bookings' to view its QR code, download PDF, or save for offline access.";
        }
        if (lower.contains("cancel")) {
            return "To cancel a booking, go to 'My Bookings', click 'Cancel Booking' on your ticket to review the exact cancellation fee and refund amount, then confirm.";
        }
        if (lower.contains("payment")) {
            if (user == null) return "Log in and check 'My Bookings' to see your payment status and Razorpay transaction ID.";
            List<Payment> payments = paymentRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
            if (payments.isEmpty()) return "No payments recorded on your account yet.";
            Payment p = payments.get(0);
            return "Your latest payment of ₹" + Math.round(p.getAmount()) + " via " + p.getMethod()
                    + " has status: " + p.getStatus() + " (Ref: " + p.getRazorpayOrderId() + ").";
        }
        if (lower.contains("refund")) {
            if (user == null) return "Please log in and visit 'My Bookings' to track your refund progress.";
            List<Refund> refunds = refundRepository.findByUserIdOrderByRequestedAtDesc(user.getId());
            if (refunds.isEmpty()) return "You have no active refund requests. Cancelled eligible bookings show live refund tracking in 'My Bookings'.";
            Refund r = refunds.get(0);
            return "Your latest refund for booking " + r.getBooking().getBookingCode() + " (₹" + Math.round(r.getRefundAmount())
                    + ") is currently " + r.getStatus() + ". Approved refunds settle in 2–5 business days (or instantly if credited to wallet).";
        }
        return "I can help with finding your digital QR tickets, cancellations, payment status, refunds, promo codes (try PASS10), and upcoming events. Ask away!";
    }

    @SuppressWarnings("unchecked")
    public List<Long> recommendEventIdsWithGemini(User user, List<Event> candidates, List<Booking> pastBookings) {
        if (geminiApiKey == null || geminiApiKey.isBlank() || candidates.isEmpty()) return List.of();
        try {
            String pastCats = pastBookings.stream().map(b -> b.getEvent().getCategory()).distinct().collect(Collectors.joining(", "));
            String summary = candidates.stream()
                    .map(e -> e.getId() + ":" + e.getTitle() + "(" + e.getCategory() + "," + e.getCity() + ",₹" + e.getBasePrice() + ")")
                    .collect(Collectors.joining("; "));
            String prompt = "Pick up to 4 event IDs best matching user city=" + user.getCity()
                    + ", interests=" + user.getInterests()
                    + ", pastCategories=" + pastCats
                    + ". Return ONLY comma-separated numeric IDs from: " + summary;

            RestTemplate rt = new RestTemplate();
            String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + geminiApiKey;
            Map<String, Object> body = Map.of("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))));
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            ResponseEntity<Map> res = rt.postForEntity(url, new HttpEntity<>(body, headers), Map.class);
            if (res.getBody() != null && res.getBody().get("candidates") instanceof List<?> list && !list.isEmpty()) {
                Map<?, ?> first = (Map<?, ?>) list.get(0);
                Map<?, ?> content = (Map<?, ?>) first.get("content");
                List<?> parts = (List<?>) content.get("parts");
                String txt = ((Map<?, ?>) parts.get(0)).get("text").toString();
                List<Long> ids = new ArrayList<>();
                for (String token : txt.split("[^0-9]+")) {
                    if (!token.isBlank()) {
                        try { ids.add(Long.parseLong(token)); } catch (NumberFormatException ignored) {}
                    }
                }
                return ids;
            }
        } catch (Exception ignored) {}
        return List.of();
    }

    private String buildUserContext(User user) {
        if (user == null) return "Guest user (not logged in).";
        List<Booking> bookings = bookingRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        List<Refund> refunds = refundRepository.findByUserIdOrderByRequestedAtDesc(user.getId());
        String bText = bookings.stream().limit(4)
                .map(b -> b.getBookingCode() + " (" + b.getEvent().getTitle() + ", status=" + b.getStatus() + ", amount=₹" + b.getTotalAmount() + ")")
                .collect(Collectors.joining("; "));
        String rText = refunds.stream().limit(3)
                .map(r -> r.getBooking().getBookingCode() + " refund=₹" + r.getRefundAmount() + " status=" + r.getStatus())
                .collect(Collectors.joining("; "));
        return "User: " + user.getName() + ", City: " + user.getCity()
                + ", Bookings: [" + (bText.isEmpty() ? "None" : bText) + "]"
                + ", Refunds: [" + (rText.isEmpty() ? "None" : rText) + "]";
    }
}

