package com.passmaster.controller;

import com.passmaster.entity.Coupon;
import com.passmaster.entity.User;
import com.passmaster.repository.CouponRepository;
import com.passmaster.repository.UserRepository;
import com.passmaster.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final UserRepository userRepository;
    private final CouponRepository couponRepository;

    private User getUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new SecurityException("User not found."));
    }

    @GetMapping
    public List<Map<String, Object>> myBookings(Authentication auth) {
        return bookingService.getUserBookings(getUser(auth).getId());
    }

    @GetMapping("/coupons")
    public List<Coupon> availableCoupons() {
        return couponRepository.findAll().stream().filter(Coupon::isActive).toList();
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/lock-and-create")
    public Map<String, Object> lockAndCreate(Authentication auth, @RequestBody Map<String, Object> req) {
        User user = getUser(auth);
        Long eventId = Long.parseLong(req.get("eventId").toString());
        Long tierId = req.get("tierId") != null ? Long.parseLong(req.get("tierId").toString()) : null;
        Integer quantity = req.get("quantity") != null ? Integer.parseInt(req.get("quantity").toString()) : null;
        String promoCode = req.get("promoCode") != null ? req.get("promoCode").toString() : null;
        boolean groupBooking = Boolean.TRUE.equals(req.get("groupBooking"));
        boolean splitEnabled = Boolean.TRUE.equals(req.get("splitEnabled"));

        List<Long> seatIds = new ArrayList<>();
        if (req.get("seatIds") instanceof List<?> list) {
            for (Object item : list) {
                seatIds.add(Long.parseLong(item.toString()));
            }
        }
        List<String> splitEmails = new ArrayList<>();
        if (req.get("splitEmails") instanceof List<?> list) {
            for (Object item : list) {
                splitEmails.add(item.toString());
            }
        }

        return bookingService.lockSeatsAndCreatePendingBooking(
                user, eventId, tierId, seatIds, quantity, promoCode, groupBooking, splitEnabled, splitEmails);
    }

    @GetMapping("/{id}/cancel-preview")
    public Map<String, Object> cancelPreview(@PathVariable Long id, Authentication auth) {
        return bookingService.previewCancellation(id, getUser(auth));
    }

    @PostMapping("/{id}/cancel")
    public Map<String, Object> cancelBooking(@PathVariable Long id, Authentication auth, @RequestBody(required = false) Map<String, String> req) {
        String reason = req != null ? req.get("reason") : "";
        return bookingService.cancelBooking(id, getUser(auth), reason);
    }

    @PostMapping("/{id}/transfer")
    public Map<String, Object> transferTicket(@PathVariable Long id, Authentication auth, @RequestBody Map<String, String> req) {
        return bookingService.transferTicket(id, getUser(auth), req.get("targetEmail"));
    }

    @PostMapping("/{id}/split-pay")
    public Map<String, Object> paySplitShare(@PathVariable Long id, @RequestBody Map<String, String> req) {
        return bookingService.paySplitShare(id, req.get("email"));
    }
}

