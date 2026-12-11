package com.passmaster.service;

import com.passmaster.entity.*;
import com.passmaster.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ResaleService {

    private final ResaleListingRepository resaleRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final BookingService bookingService;

    public List<Map<String, Object>> getActiveListings() {
        return resaleRepository.findByStatusOrderByCreatedAtDesc("LISTED").stream()
                .map(this::toDto).toList();
    }

    @Transactional
    public Map<String, Object> listTicketForResale(Long bookingId, User seller, double resalePrice) {
        Booking b = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found."));
        if (!b.getUser().getId().equals(seller.getId())) throw new SecurityException("Unauthorized.");
        if (!"CONFIRMED".equals(b.getStatus()) || b.isCheckedIn()) {
            throw new IllegalStateException("Only unused confirmed tickets can be listed for resale.");
        }
        double maxAllowed = Math.round(b.getTotalAmount() * 1.2 * 100.0) / 100.0;
        if (resalePrice <= 0 || resalePrice > maxAllowed) {
            throw new IllegalArgumentException("Resale price must be between ₹1 and ₹" + Math.round(maxAllowed) + " (120% cap).");
        }

        b.setStatus("RESOLD");
        bookingRepository.save(b);

        ResaleListing listing = resaleRepository.save(ResaleListing.builder()
                .booking(b)
                .sellerUserId(seller.getId())
                .sellerName(seller.getName())
                .event(b.getEvent())
                .seatLabels(b.getSeatLabels())
                .tierName(b.getTierName())
                .originalPrice(b.getTotalAmount())
                .resalePrice(resalePrice)
                .status("LISTED")
                .createdAt(LocalDateTime.now())
                .build());

        return toDto(listing);
    }

    @Transactional
    public Map<String, Object> buyResaleTicket(Long listingId, User buyer) {
        ResaleListing listing = resaleRepository.findById(listingId)
                .orElseThrow(() -> new IllegalArgumentException("Listing not found."));
        if (!"LISTED".equals(listing.getStatus())) {
            throw new IllegalStateException("This resale ticket is no longer available.");
        }
        if (listing.getSellerUserId().equals(buyer.getId())) {
            throw new IllegalArgumentException("You cannot buy your own resale ticket.");
        }

        Booking b = listing.getBooking();
        b.setUser(buyer);
        b.setStatus("CONFIRMED");
        b.setTotalAmount(listing.getResalePrice());
        b.setQrToken("QR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        bookingRepository.save(b);

        listing.setStatus("SOLD");
        listing.setBuyerUserId(buyer.getId());
        resaleRepository.save(listing);

        userRepository.findById(listing.getSellerUserId()).ifPresent(seller -> {
            seller.setWalletBalance(Math.round((seller.getWalletBalance() + listing.getResalePrice()) * 100.0) / 100.0);
            userRepository.save(seller);
            notificationService.notifyUser(seller.getId(), "Resale Ticket Sold!",
                    "Your ticket for '" + listing.getEvent().getTitle() + "' sold for ₹" + Math.round(listing.getResalePrice()) + "!",
                    "SYSTEM");
        });
        notificationService.notifyUser(buyer.getId(), "Resale Ticket Purchased!",
                "You now own ticket " + b.getBookingCode() + " for '" + listing.getEvent().getTitle() + "'.",
                "BOOKING");

        return bookingService.toBookingDto(b);
    }

    private Map<String, Object> toDto(ResaleListing r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("bookingCode", r.getBooking().getBookingCode());
        m.put("eventId", r.getEvent().getId());
        m.put("eventTitle", r.getEvent().getTitle());
        m.put("city", r.getEvent().getCity());
        m.put("venue", r.getEvent().getVenue());
        m.put("eventDateTime", r.getEvent().getEventDateTime() != null ? r.getEvent().getEventDateTime().toString() : "");
        m.put("sellerName", r.getSellerName());
        m.put("tierName", r.getTierName());
        m.put("seatLabels", r.getSeatLabels());
        m.put("originalPrice", r.getOriginalPrice());
        m.put("resalePrice", r.getResalePrice());
        m.put("status", r.getStatus());
        return m;
    }
}

