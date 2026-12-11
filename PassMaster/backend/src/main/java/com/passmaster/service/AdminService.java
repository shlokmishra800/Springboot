package com.passmaster.service;

import com.passmaster.entity.*;
import com.passmaster.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final TicketTierRepository tierRepository;
    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final CouponRepository couponRepository;
    private final FraudAlertRepository fraudAlertRepository;
    private final BookingService bookingService;
    private final EventService eventService;
    private final AuthService authService;
    private final NotificationService notificationService;

    public Map<String, Object> getAnalytics() {
        List<User> users = userRepository.findAll();
        List<Event> events = eventRepository.findAll();
        List<Booking> bookings = bookingRepository.findAllByOrderByCreatedAtDesc();

        long totalBookings = bookings.size();
        long cancelledCount = bookings.stream().filter(b -> "CANCELLED".equals(b.getStatus())).count();
        long confirmedCount = bookings.stream().filter(b -> "CONFIRMED".equals(b.getStatus())).count();
        int totalTicketsSold = bookings.stream()
                .filter(b -> "CONFIRMED".equals(b.getStatus()))
                .mapToInt(Booking::getQuantity).sum();
        double totalRevenue = bookings.stream()
                .filter(b -> "CONFIRMED".equals(b.getStatus()))
                .mapToDouble(Booking::getTotalAmount).sum();
        double cancellationPct = totalBookings == 0 ? 0.0
                : Math.round((cancelledCount * 100.0 / totalBookings) * 10.0) / 10.0;

        // Daily revenue (last 7 days)
        Map<String, Double> dailyMap = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            dailyMap.put(d.toString(), 0.0);
        }
        for (Booking b : bookings) {
            if ("CONFIRMED".equals(b.getStatus())) {
                String key = b.getCreatedAt().toLocalDate().toString();
                if (dailyMap.containsKey(key)) {
                    dailyMap.put(key, Math.round((dailyMap.get(key) + b.getTotalAmount()) * 100.0) / 100.0);
                }
            }
        }
        List<Map<String, Object>> dailyRevenue = dailyMap.entrySet().stream()
                .map(en -> Map.<String, Object>of("date", en.getKey(), "revenue", en.getValue()))
                .toList();

        // Monthly revenue (last 6 months)
        Map<String, Double> monthlyMap = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            LocalDate m = LocalDate.now().minusMonths(i);
            String label = m.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + m.getYear();
            monthlyMap.put(label, 0.0);
        }
        for (Booking b : bookings) {
            if ("CONFIRMED".equals(b.getStatus())) {
                String label = b.getCreatedAt().getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                        + " " + b.getCreatedAt().getYear();
                if (monthlyMap.containsKey(label)) {
                    monthlyMap.put(label, Math.round((monthlyMap.get(label) + b.getTotalAmount()) * 100.0) / 100.0);
                }
            }
        }
        List<Map<String, Object>> monthlyRevenue = monthlyMap.entrySet().stream()
                .map(en -> Map.<String, Object>of("month", en.getKey(), "revenue", en.getValue()))
                .toList();

        // Revenue by category
        Map<String, Double> catRev = new LinkedHashMap<>();
        for (Booking b : bookings) {
            if ("CONFIRMED".equals(b.getStatus())) {
                String cat = b.getEvent().getCategory();
                catRev.put(cat, Math.round((catRev.getOrDefault(cat, 0.0) + b.getTotalAmount()) * 100.0) / 100.0);
            }
        }
        List<Map<String, Object>> revenueByCategory = catRev.entrySet().stream()
                .map(en -> Map.<String, Object>of("category", en.getKey(), "revenue", en.getValue()))
                .toList();

        // Most popular events
        List<Map<String, Object>> popularEvents = events.stream()
                .sorted((a, b) -> Integer.compare(b.getPopularityScore(), a.getPopularityScore()))
                .limit(5)
                .map(e -> Map.<String, Object>of(
                        "id", e.getId(),
                        "title", e.getTitle(),
                        "category", e.getCategory(),
                        "popularityScore", e.getPopularityScore(),
                        "ticketsSold", bookings.stream()
                                .filter(bk -> bk.getEvent().getId().equals(e.getId()) && "CONFIRMED".equals(bk.getStatus()))
                                .mapToInt(Booking::getQuantity).sum()
                )).toList();

        // Most active customers
        Map<Long, List<Booking>> byUser = new HashMap<>();
        for (Booking b : bookings) {
            if ("CONFIRMED".equals(b.getStatus())) {
                byUser.computeIfAbsent(b.getUser().getId(), k -> new ArrayList<>()).add(b);
            }
        }
        List<Map<String, Object>> activeCustomers = byUser.entrySet().stream()
                .map(en -> {
                    User u = en.getValue().get(0).getUser();
                    double spent = en.getValue().stream().mapToDouble(Booking::getTotalAmount).sum();
                    return Map.<String, Object>of(
                            "id", u.getId(),
                            "name", u.getName(),
                            "email", u.getEmail(),
                            "bookingsCount", en.getValue().size(),
                            "totalSpent", Math.round(spent * 100.0) / 100.0
                    );
                })
                .sorted((a, b) -> Integer.compare((int) b.get("bookingsCount"), (int) a.get("bookingsCount")))
                .limit(5)
                .toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalUsers", users.size());
        res.put("totalBookings", totalBookings);
        res.put("confirmedBookings", confirmedCount);
        res.put("totalTicketsSold", totalTicketsSold);
        res.put("totalRevenue", Math.round(totalRevenue * 100.0) / 100.0);
        res.put("activeEvents", events.stream().filter(Event::isActive).count());
        res.put("cancellationPercent", cancellationPct);
        res.put("dailyRevenue", dailyRevenue);
        res.put("monthlyRevenue", monthlyRevenue);
        res.put("revenueByCategory", revenueByCategory);
        res.put("popularEvents", popularEvents);
        res.put("activeCustomers", activeCustomers);
        return res;
    }

    public List<Map<String, Object>> listUsers() {
        return userRepository.findAll().stream().map(authService::sanitizeUser).toList();
    }

    public Map<String, Object> toggleBlockUser(Long userId) {
        User u = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found."));
        if ("ADMIN".equals(u.getRole())) throw new IllegalArgumentException("Cannot block an admin user.");
        u.setBlocked(!u.isBlocked());
        return authService.sanitizeUser(userRepository.save(u));
    }

    @Transactional
    public Map<String, Object> createOrUpdateEvent(Long id, Map<String, Object> req) {
        Event e = id != null
                ? eventRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Event not found."))
                : new Event();

        boolean isNew = (id == null);
        e.setTitle(String.valueOf(req.getOrDefault("title", e.getTitle())));
        e.setDescription(String.valueOf(req.getOrDefault("description", e.getDescription() != null ? e.getDescription() : "")));
        e.setCategory(String.valueOf(req.getOrDefault("category", "Concert")));
        e.setCity(String.valueOf(req.getOrDefault("city", "Mumbai")));
        e.setVenue(String.valueOf(req.getOrDefault("venue", "Main Arena")));
        e.setAddress(String.valueOf(req.getOrDefault("address", e.getVenue() + ", " + e.getCity())));
        if (req.get("distanceKm") != null) e.setDistanceKm(Double.parseDouble(req.get("distanceKm").toString()));
        else if (isNew) e.setDistanceKm(3.5);

        if (req.get("eventDateTime") != null && !req.get("eventDateTime").toString().isBlank()) {
            String dt = req.get("eventDateTime").toString();
            if (dt.length() == 16) dt += ":00";
            e.setEventDateTime(LocalDateTime.parse(dt));
        } else if (isNew) {
            e.setEventDateTime(LocalDateTime.now().plusDays(7));
        }

        e.setImageUrl(String.valueOf(req.getOrDefault("imageUrl", "")));
        if (req.get("basePrice") != null) e.setBasePrice(Double.parseDouble(req.get("basePrice").toString()));
        else if (isNew) e.setBasePrice(299.0);

        if (req.get("trending") != null) e.setTrending(Boolean.parseBoolean(req.get("trending").toString()));
        if (req.get("wheelchairAccessible") != null) e.setWheelchairAccessible(Boolean.parseBoolean(req.get("wheelchairAccessible").toString()));
        if (req.get("groupRecommended") != null) e.setGroupRecommended(Boolean.parseBoolean(req.get("groupRecommended").toString()));
        if (req.get("outdoor") != null) e.setOutdoor(Boolean.parseBoolean(req.get("outdoor").toString()));
        if (req.get("weatherAlert") != null) e.setWeatherAlert(req.get("weatherAlert").toString());
        if (req.get("parkingInfo") != null) e.setParkingInfo(req.get("parkingInfo").toString());
        if (req.get("parkingFee") != null) e.setParkingFee(Double.parseDouble(req.get("parkingFee").toString()));
        if (req.get("queueEnabled") != null) e.setQueueEnabled(Boolean.parseBoolean(req.get("queueEnabled").toString()));
        if (req.get("lastMinuteDealPercent") != null) e.setLastMinuteDealPercent(Integer.parseInt(req.get("lastMinuteDealPercent").toString()));
        if (req.get("cancellationFeePercent") != null) e.setCancellationFeePercent(Integer.parseInt(req.get("cancellationFeePercent").toString()));
        e.setActive(req.get("active") == null || Boolean.parseBoolean(req.get("active").toString()));

        Event saved = eventRepository.save(e);

        if (isNew) {
            createStandardTiersAndSeats(saved,
                    req.get("silverPrice") != null ? Double.parseDouble(req.get("silverPrice").toString()) : saved.getBasePrice(),
                    req.get("goldPrice") != null ? Double.parseDouble(req.get("goldPrice").toString()) : saved.getBasePrice() * 2,
                    req.get("platinumPrice") != null ? Double.parseDouble(req.get("platinumPrice").toString()) : saved.getBasePrice() * 3.3,
                    req.get("vipPrice") != null ? Double.parseDouble(req.get("vipPrice").toString()) : saved.getBasePrice() * 5
            );
        } else {
            eventService.evaluatePriceAlertsForEvent(saved);
        }

        return eventService.toEventDto(saved, tierRepository.findByEventId(saved.getId()));
    }

    @Transactional
    public void createStandardTiersAndSeats(Event event, double silverPrice, double goldPrice, double platinumPrice, double vipPrice) {
        List<Object[]> specs = List.of(
                new Object[]{"Silver", silverPrice, "Standard seating, digital entry", 12, "S"},
                new Object[]{"Gold", goldPrice, "Closer stage view, priority entry", 10, "G"},
                new Object[]{"Platinum", platinumPrice, "Prime center zone, snack voucher", 8, "P"},
                new Object[]{"VIP", vipPrice, "Front row, lounge access & valet parking", 6, "V"}
        );
        for (Object[] sp : specs) {
            String name = (String) sp[0];
            double price = (double) sp[1];
            String perks = (String) sp[2];
            int count = (int) sp[3];
            String prefix = (String) sp[4];

            TicketTier tier = tierRepository.save(TicketTier.builder()
                    .event(event).name(name).price(Math.round(price)).perks(perks)
                    .totalSeats(count).availableSeats(count).build());

            List<Seat> seats = new ArrayList<>();
            for (int i = 1; i <= count; i++) {
                seats.add(Seat.builder()
                        .event(event)
                        .tier(tier)
                        .rowLabel(prefix)
                        .seatNumber(i)
                        .seatLabel(prefix + "-" + i)
                        .status("AVAILABLE")
                        .build());
            }
            seatRepository.saveAll(seats);
        }
    }

    @Transactional
    public void deleteEvent(Long eventId) {
        Event e = eventRepository.findById(eventId).orElseThrow(() -> new IllegalArgumentException("Event not found."));
        e.setActive(false);
        eventRepository.save(e);
    }

    @Transactional
    public Map<String, Object> updateTierPrice(Long tierId, double newPrice) {
        TicketTier t = tierRepository.findById(tierId).orElseThrow(() -> new IllegalArgumentException("Tier not found."));
        t.setPrice(newPrice);
        tierRepository.save(t);
        if ("Silver".equalsIgnoreCase(t.getName())) {
            Event e = t.getEvent();
            e.setBasePrice(newPrice);
            eventRepository.save(e);
            eventService.evaluatePriceAlertsForEvent(e);
        }
        return Map.of("id", t.getId(), "name", t.getName(), "price", t.getPrice());
    }

    public List<Map<String, Object>> listAllBookings() {
        return bookingRepository.findAllByOrderByCreatedAtDesc().stream().map(bookingService::toBookingDto).toList();
    }

    public List<Map<String, Object>> listAllPayments() {
        return paymentRepository.findAllByOrderByCreatedAtDesc().stream().map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("bookingCode", p.getBooking().getBookingCode());
            m.put("userId", p.getUserId());
            m.put("amount", p.getAmount());
            m.put("method", p.getMethod());
            m.put("gateway", p.getGateway());
            m.put("razorpayOrderId", p.getRazorpayOrderId());
            m.put("razorpayPaymentId", p.getRazorpayPaymentId());
            m.put("status", p.getStatus());
            m.put("createdAt", p.getCreatedAt().toString());
            return m;
        }).toList();
    }

    public List<Map<String, Object>> listAllRefunds() {
        return refundRepository.findAllByOrderByRequestedAtDesc().stream().map(bookingService::toRefundDto).toList();
    }

    @Transactional
    public Map<String, Object> processRefund(Long refundId, String status) {
        Refund r = refundRepository.findById(refundId).orElseThrow(() -> new IllegalArgumentException("Refund not found."));
        r.setStatus(status);
        if ("PROCESSED".equals(status)) r.setProcessedAt(LocalDateTime.now());
        refundRepository.save(r);
        notificationService.notifyUser(r.getUserId(), "Refund Status Updated",
                "Refund for " + r.getBooking().getBookingCode() + " is now " + status + ".", "REFUND");
        return bookingService.toRefundDto(r);
    }

    public List<Coupon> listCoupons() {
        return couponRepository.findAll();
    }

    public Coupon createCoupon(Map<String, Object> req) {
        String code = String.valueOf(req.get("code")).trim().toUpperCase();
        if (code.isEmpty()) throw new IllegalArgumentException("Coupon code is required.");
        return couponRepository.save(Coupon.builder()
                .code(code)
                .description(String.valueOf(req.getOrDefault("description", "Promotional discount")))
                .discountPercent(Integer.parseInt(req.getOrDefault("discountPercent", 10).toString()))
                .maxDiscount(Double.parseDouble(req.getOrDefault("maxDiscount", 300).toString()))
                .minOrderAmount(Double.parseDouble(req.getOrDefault("minOrderAmount", 200).toString()))
                .active(true)
                .expiresAt(LocalDateTime.now().plusMonths(6))
                .build());
    }

    public Coupon toggleCoupon(Long id) {
        Coupon c = couponRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Coupon not found."));
        c.setActive(!c.isActive());
        return couponRepository.save(c);
    }

    @Transactional
    public Map<String, Object> verifyAndCheckInQr(String codeOrToken, boolean performCheckIn) {
        String input = codeOrToken == null ? "" : codeOrToken.trim();
        Optional<Booking> opt = bookingRepository.findByQrToken(input);
        if (opt.isEmpty()) opt = bookingRepository.findByBookingCode(input.toUpperCase());

        if (opt.isEmpty()) {
            return Map.of("valid", false, "status", "INVALID", "message", "No ticket found matching: " + input);
        }
        Booking b = opt.get();
        if (!"CONFIRMED".equals(b.getStatus())) {
            return Map.of("valid", false, "status", b.getStatus(), "message", "Ticket is " + b.getStatus() + " and cannot be used for entry.", "booking", bookingService.toBookingDto(b));
        }
        if (b.isCheckedIn()) {
            return Map.of("valid", false, "status", "ALREADY_CHECKED_IN", "message", "Ticket was already checked in at " + b.getCheckedInAt(), "booking", bookingService.toBookingDto(b));
        }
        if (performCheckIn) {
            b.setCheckedIn(true);
            b.setCheckedInAt(LocalDateTime.now());
            bookingRepository.save(b);
            return Map.of("valid", true, "status", "CHECKED_IN", "message", "Entry approved! Checked in " + b.getUser().getName(), "booking", bookingService.toBookingDto(b));
        }
        return Map.of("valid", true, "status", "VALID", "message", "Genuine ticket verified for " + b.getUser().getName(), "booking", bookingService.toBookingDto(b));
    }

    public List<FraudAlert> listFraudAlerts() {
        return fraudAlertRepository.findAllByOrderByCreatedAtDesc();
    }

    public FraudAlert resolveFraudAlert(Long id) {
        FraudAlert a = fraudAlertRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Alert not found."));
        a.setResolved(true);
        return fraudAlertRepository.save(a);
    }
}

