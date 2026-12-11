package com.passmaster.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.passmaster.entity.*;
import com.passmaster.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final TicketTierRepository tierRepository;
    private final SeatRepository seatRepository;
    private final CouponRepository couponRepository;
    private final RefundRepository refundRepository;
    private final UserRepository userRepository;
    private final FraudAlertRepository fraudAlertRepository;
    private final NotificationService notificationService;
    private final EventService eventService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional
    public Map<String, Object> lockSeatsAndCreatePendingBooking(
            User user, Long eventId, Long tierId, List<Long> seatIds,
            Integer quantity, String promoCode, boolean groupBooking,
            boolean splitEnabled, List<String> splitEmails) {

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Event not found."));

        // Release any expired locks on this event first
        releaseExpiredLocksNow();

        // Fraud check: too many pending/recent bookings in last 10 mins
        long pendingCount = bookingRepository.countByUserIdAndStatus(user.getId(), "PENDING_PAYMENT");
        if (pendingCount >= 5) {
            fraudAlertRepository.save(FraudAlert.builder()
                    .userId(user.getId())
                    .userEmail(user.getEmail())
                    .reason("Excessive concurrent pending seat locks (" + pendingCount + ")")
                    .severity("MEDIUM")
                    .resolved(false)
                    .createdAt(LocalDateTime.now())
                    .build());
        }

        List<Seat> chosenSeats = new ArrayList<>();
        TicketTier chosenTier;

        if (seatIds != null && !seatIds.isEmpty()) {
            for (Long sid : seatIds) {
                Seat seat = seatRepository.findById(sid)
                        .orElseThrow(() -> new IllegalArgumentException("Seat not found: " + sid));
                if (!seat.getEvent().getId().equals(eventId)) {
                    throw new IllegalArgumentException("Seat does not belong to this event.");
                }
                if ("BOOKED".equals(seat.getStatus())) {
                    throw new IllegalStateException("Seat " + seat.getSeatLabel() + " is already booked.");
                }
                if ("LOCKED".equals(seat.getStatus()) && !Objects.equals(seat.getLockedByUserId(), user.getId())) {
                    throw new IllegalStateException("Seat " + seat.getSeatLabel() + " is temporarily reserved by another user.");
                }
                chosenSeats.add(seat);
            }
            chosenTier = chosenSeats.get(0).getTier();
        } else {
            int qty = (quantity != null && quantity > 0) ? quantity : 1;
            chosenTier = tierRepository.findById(tierId)
                    .orElseThrow(() -> new IllegalArgumentException("Ticket tier not found."));
            List<Seat> available = seatRepository.findByTierIdOrderByIdAsc(tierId).stream()
                    .filter(s -> "AVAILABLE".equals(s.getStatus())
                            || ("LOCKED".equals(s.getStatus()) && Objects.equals(s.getLockedByUserId(), user.getId())))
                    .limit(qty)
                    .toList();
            if (available.size() < qty) {
                throw new IllegalStateException("Not enough seats available in " + chosenTier.getName() + " tier.");
            }
            chosenSeats.addAll(available);
        }

        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(5);
        for (Seat s : chosenSeats) {
            s.setStatus("LOCKED");
            s.setLockedByUserId(user.getId());
            s.setLockExpiresAt(expiresAt);
        }
        seatRepository.saveAll(chosenSeats);
        syncTierAvailability(eventId);

        double unitPrice = 0.0;
        for (Seat s : chosenSeats) {
            unitPrice += eventService.getDiscountedPrice(event, s.getTier().getPrice());
        }
        double subtotal = Math.round(unitPrice * 100.0) / 100.0;
        double convenienceFee = Math.round((subtotal * 0.05 + 20.0) * 100.0) / 100.0;
        double discount = 0.0;
        String appliedCode = null;

        if (promoCode != null && !promoCode.isBlank()) {
            Optional<Coupon> opt = couponRepository.findByCodeIgnoreCase(promoCode.trim());
            if (opt.isEmpty()) throw new IllegalArgumentException("Invalid promo code.");
            Coupon c = opt.get();
            if (!c.isActive() || (c.getExpiresAt() != null && c.getExpiresAt().isBefore(LocalDateTime.now()))) {
                throw new IllegalArgumentException("Promo code is expired or inactive.");
            }
            if (subtotal < c.getMinOrderAmount()) {
                throw new IllegalArgumentException("Minimum order of ₹" + Math.round(c.getMinOrderAmount()) + " required for " + c.getCode());
            }
            discount = Math.min(subtotal * (c.getDiscountPercent() / 100.0), c.getMaxDiscount());
            discount = Math.round(discount * 100.0) / 100.0;
            appliedCode = c.getCode().toUpperCase();
        }

        double totalAmount = Math.max(0.0, Math.round((subtotal + convenienceFee - discount) * 100.0) / 100.0);

        String splitJson = null;
        if (splitEnabled && splitEmails != null && !splitEmails.isEmpty()) {
            List<String> participants = new ArrayList<>();
            participants.add(user.getEmail());
            for (String em : splitEmails) {
                if (em != null && !em.isBlank()) participants.add(em.trim().toLowerCase());
            }
            double perPerson = Math.round((totalAmount / participants.size()) * 100.0) / 100.0;
            List<Map<String, Object>> shares = new ArrayList<>();
            for (int i = 0; i < participants.size(); i++) {
                Map<String, Object> share = new LinkedHashMap<>();
                share.put("email", participants.get(i));
                share.put("amount", perPerson);
                share.put("status", i == 0 ? "PAID" : "PENDING");
                shares.add(share);
            }
            try { splitJson = objectMapper.writeValueAsString(shares); } catch (Exception ignored) {}
        }

        String bookingCode = "PM-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String qrToken = "QR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();

        Booking booking = bookingRepository.save(Booking.builder()
                .bookingCode(bookingCode)
                .user(user)
                .event(event)
                .tierName(chosenTier.getName())
                .seatLabels(chosenSeats.stream().map(Seat::getSeatLabel).collect(Collectors.joining(", ")))
                .seatIds(chosenSeats.stream().map(s -> String.valueOf(s.getId())).collect(Collectors.joining(",")))
                .quantity(chosenSeats.size())
                .ticketSubtotal(subtotal)
                .convenienceFee(convenienceFee)
                .discountAmount(discount)
                .promoCodeUsed(appliedCode)
                .totalAmount(totalAmount)
                .status("PENDING_PAYMENT")
                .checkedIn(false)
                .qrToken(qrToken)
                .groupBooking(groupBooking || chosenSeats.size() > 1)
                .splitEnabled(splitEnabled)
                .splitSharesJson(splitJson)
                .createdAt(LocalDateTime.now())
                .build());

        Map<String, Object> res = toBookingDto(booking);
        res.put("lockExpiresAt", expiresAt.toString());
        return res;
    }

    @Transactional
    public Map<String, Object> previewCancellation(Long bookingId, User user) {
        Booking b = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        if (!b.getUser().getId().equals(user.getId())) throw new SecurityException("Unauthorized.");
        if (!"CONFIRMED".equals(b.getStatus())) throw new IllegalStateException("Only confirmed bookings can be cancelled.");

        int feePct = b.getEvent().getCancellationFeePercent();
        double fee = Math.round(b.getTotalAmount() * (feePct / 100.0) * 100.0) / 100.0;
        double refundable = Math.max(0.0, Math.round((b.getTotalAmount() - fee) * 100.0) / 100.0);
        return Map.of(
                "bookingId", b.getId(),
                "bookingCode", b.getBookingCode(),
                "totalPaid", b.getTotalAmount(),
                "cancellationFeePercent", feePct,
                "cancellationFee", fee,
                "refundableAmount", refundable
        );
    }

    @Transactional
    public Map<String, Object> cancelBooking(Long bookingId, User user, String reason) {
        Booking b = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        if (!b.getUser().getId().equals(user.getId()) && !"ADMIN".equals(user.getRole())) {
            throw new SecurityException("Unauthorized.");
        }
        if (!"CONFIRMED".equals(b.getStatus())) {
            throw new IllegalStateException("Only confirmed bookings can be cancelled.");
        }

        int feePct = b.getEvent().getCancellationFeePercent();
        double fee = Math.round(b.getTotalAmount() * (feePct / 100.0) * 100.0) / 100.0;
        double refundable = Math.max(0.0, Math.round((b.getTotalAmount() - fee) * 100.0) / 100.0);

        b.setStatus("CANCELLED");
        bookingRepository.save(b);

        releaseBookingSeats(b);

        Refund refund = refundRepository.save(Refund.builder()
                .booking(b)
                .userId(b.getUser().getId())
                .originalAmount(b.getTotalAmount())
                .cancellationFee(fee)
                .refundAmount(refundable)
                .status("PROCESSING")
                .reason(reason == null || reason.isBlank() ? "Customer requested cancellation" : reason.trim())
                .requestedAt(LocalDateTime.now())
                .build());

        // Instant automatic refund credit to PassMaster wallet for smooth demo + notification
        User owner = b.getUser();
        owner.setWalletBalance(Math.round((owner.getWalletBalance() + refundable) * 100.0) / 100.0);
        userRepository.save(owner);
        refund.setStatus("PROCESSED");
        refund.setProcessedAt(LocalDateTime.now());
        refundRepository.save(refund);

        notificationService.notifyUser(owner.getId(), "Booking Cancelled & Refund Processed",
                "Booking " + b.getBookingCode() + " cancelled. ₹" + Math.round(refundable) + " has been refunded automatically (Fee: ₹" + Math.round(fee) + ").",
                "REFUND");

        return Map.of(
                "booking", toBookingDto(b),
                "refund", toRefundDto(refund)
        );
    }

    @Transactional
    public Map<String, Object> transferTicket(Long bookingId, User currentUser, String targetEmailRaw) {
        String targetEmail = targetEmailRaw == null ? "" : targetEmailRaw.trim().toLowerCase();
        Booking b = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        if (!b.getUser().getId().equals(currentUser.getId())) throw new SecurityException("Unauthorized.");
        if (!"CONFIRMED".equals(b.getStatus()) || b.isCheckedIn()) {
            throw new IllegalStateException("Only unused confirmed tickets can be transferred.");
        }
        User recipient = userRepository.findByEmail(targetEmail)
                .orElseThrow(() -> new IllegalArgumentException("Recipient email is not registered on PassMaster: " + targetEmail));
        if (recipient.getId().equals(currentUser.getId())) {
            throw new IllegalArgumentException("Cannot transfer ticket to yourself.");
        }

        b.setUser(recipient);
        b.setQrToken("QR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        bookingRepository.save(b);

        notificationService.notifyUser(currentUser.getId(), "Ticket Transferred",
                "Ticket " + b.getBookingCode() + " was transferred to " + recipient.getEmail(), "TRANSFER");
        notificationService.notifyUser(recipient.getId(), "You Received a Ticket!",
                currentUser.getName() + " transferred ticket " + b.getBookingCode() + " (" + b.getEvent().getTitle() + ") to you.", "TRANSFER");

        return toBookingDto(b);
    }

    @Transactional
    public Map<String, Object> paySplitShare(Long bookingId, String participantEmail) {
        Booking b = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        if (b.getSplitSharesJson() == null) throw new IllegalStateException("Split payment is not enabled for this booking.");
        try {
            List<Map<String, Object>> shares = objectMapper.readValue(b.getSplitSharesJson(), new TypeReference<>() {});
            boolean updated = false;
            for (Map<String, Object> s : shares) {
                if (participantEmail.equalsIgnoreCase(String.valueOf(s.get("email")))) {
                    s.put("status", "PAID");
                    updated = true;
                }
            }
            if (!updated) throw new IllegalArgumentException("Participant not found in split list.");
            b.setSplitSharesJson(objectMapper.writeValueAsString(shares));
            bookingRepository.save(b);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Could not update split share.");
        }
        return toBookingDto(b);
    }

    public List<Map<String, Object>> getUserBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toBookingDto).toList();
    }

    @Transactional
    public void releaseExpiredLocksNow() {
        List<Seat> expired = seatRepository.findByStatusAndLockExpiresAtBefore("LOCKED", LocalDateTime.now());
        if (expired.isEmpty()) return;
        Set<Long> eventIds = new HashSet<>();
        for (Seat s : expired) {
            s.setStatus("AVAILABLE");
            s.setLockedByUserId(null);
            s.setLockExpiresAt(null);
            eventIds.add(s.getEvent().getId());
        }
        seatRepository.saveAll(expired);
        eventIds.forEach(this::syncTierAvailability);
    }

    public void releaseBookingSeats(Booking b) {
        if (b.getSeatIds() == null || b.getSeatIds().isBlank()) return;
        for (String idStr : b.getSeatIds().split(",")) {
            try {
                Long sid = Long.parseLong(idStr.trim());
                seatRepository.findById(sid).ifPresent(seat -> {
                    seat.setStatus("AVAILABLE");
                    seat.setLockedByUserId(null);
                    seat.setLockExpiresAt(null);
                    seatRepository.save(seat);
                });
            } catch (NumberFormatException ignored) {}
        }
        syncTierAvailability(b.getEvent().getId());
    }

    public void syncTierAvailability(Long eventId) {
        List<TicketTier> tiers = tierRepository.findByEventId(eventId);
        for (TicketTier tier : tiers) {
            long avail = seatRepository.countByTierIdAndStatus(tier.getId(), "AVAILABLE");
            tier.setAvailableSeats((int) avail);
        }
        tierRepository.saveAll(tiers);
    }

    public Map<String, Object> toBookingDto(Booking b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("bookingCode", b.getBookingCode());
        m.put("userId", b.getUser().getId());
        m.put("customerName", b.getUser().getName());
        m.put("customerEmail", b.getUser().getEmail());
        m.put("eventId", b.getEvent().getId());
        m.put("eventTitle", b.getEvent().getTitle());
        m.put("eventCategory", b.getEvent().getCategory());
        m.put("venue", b.getEvent().getVenue());
        m.put("city", b.getEvent().getCity());
        m.put("eventDateTime", b.getEvent().getEventDateTime() != null ? b.getEvent().getEventDateTime().toString() : "");
        m.put("tierName", b.getTierName());
        m.put("seatLabels", b.getSeatLabels());
        m.put("quantity", b.getQuantity());
        m.put("ticketSubtotal", b.getTicketSubtotal());
        m.put("convenienceFee", b.getConvenienceFee());
        m.put("discountAmount", b.getDiscountAmount());
        m.put("promoCodeUsed", b.getPromoCodeUsed());
        m.put("totalAmount", b.getTotalAmount());
        m.put("status", b.getStatus());
        m.put("checkedIn", b.isCheckedIn());
        m.put("qrToken", b.getQrToken());
        m.put("groupBooking", b.isGroupBooking());
        m.put("splitEnabled", b.isSplitEnabled());
        m.put("createdAt", b.getCreatedAt().toString());
        if (b.getSplitSharesJson() != null) {
            try {
                m.put("splitShares", objectMapper.readValue(b.getSplitSharesJson(), new TypeReference<List<Map<String, Object>>>() {}));
            } catch (Exception e) {
                m.put("splitShares", List.of());
            }
        } else {
            m.put("splitShares", List.of());
        }
        refundRepository.findByBookingId(b.getId()).ifPresent(r -> m.put("refund", toRefundDto(r)));
        return m;
    }

    public Map<String, Object> toRefundDto(Refund r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("bookingId", r.getBooking().getId());
        m.put("bookingCode", r.getBooking().getBookingCode());
        m.put("originalAmount", r.getOriginalAmount());
        m.put("cancellationFee", r.getCancellationFee());
        m.put("refundAmount", r.getRefundAmount());
        m.put("status", r.getStatus());
        m.put("reason", r.getReason());
        m.put("requestedAt", r.getRequestedAt().toString());
        m.put("processedAt", r.getProcessedAt() != null ? r.getProcessedAt().toString() : null);
        return m;
    }
}

