package com.passmaster.service;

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
public class EventService {

    private final EventRepository eventRepository;
    private final TicketTierRepository tierRepository;
    private final SeatRepository seatRepository;
    private final ReviewRepository reviewRepository;
    private final RecentlyViewedRepository recentlyViewedRepository;
    private final WishlistRepository wishlistRepository;
    private final PriceAlertRepository priceAlertRepository;
    private final BookingRepository bookingRepository;
    private final NotificationService notificationService;
    private final GeminiService geminiService;

    public List<Map<String, Object>> searchEvents(
            String query, String category, String city, String date,
            Double minPrice, Double maxPrice, Boolean accessibleOnly,
            Boolean availableOnly, Boolean nearbyOnly, Boolean weekendOnly,
            Boolean lastMinuteOnly, Boolean groupOnly, String sortBy) {

        List<Event> events = eventRepository.findByActiveTrueOrderByEventDateTimeAsc();

        List<Map<String, Object>> results = new ArrayList<>();
        for (Event e : events) {
            if (query != null && !query.isBlank()) {
                String q = query.toLowerCase();
                boolean matches = e.getTitle().toLowerCase().contains(q)
                        || e.getVenue().toLowerCase().contains(q)
                        || e.getCity().toLowerCase().contains(q)
                        || e.getCategory().toLowerCase().contains(q);
                if (!matches) continue;
            }
            if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)
                    && !e.getCategory().equalsIgnoreCase(category)) continue;
            if (city != null && !city.isBlank() && !"ALL".equalsIgnoreCase(city)
                    && !e.getCity().equalsIgnoreCase(city)) continue;
            if (date != null && !date.isBlank() && e.getEventDateTime() != null
                    && !e.getEventDateTime().toLocalDate().toString().equals(date)) continue;
            if (Boolean.TRUE.equals(accessibleOnly) && !e.isWheelchairAccessible()) continue;
            if (Boolean.TRUE.equals(nearbyOnly) && e.getDistanceKm() > 5.0) continue;
            if (Boolean.TRUE.equals(lastMinuteOnly) && e.getLastMinuteDealPercent() <= 0) continue;
            if (Boolean.TRUE.equals(groupOnly) && !e.isGroupRecommended()) continue;
            if (Boolean.TRUE.equals(weekendOnly) && e.getEventDateTime() != null) {
                int dow = e.getEventDateTime().getDayOfWeek().getValue();
                if (dow < 5) continue;
            }

            double effectivePrice = getDiscountedPrice(e, e.getBasePrice());
            if (minPrice != null && effectivePrice < minPrice) continue;
            if (maxPrice != null && effectivePrice > maxPrice) continue;

            List<TicketTier> tiers = tierRepository.findByEventId(e.getId());
            int totalAvailable = tiers.stream().mapToInt(TicketTier::getAvailableSeats).sum();
            if (Boolean.TRUE.equals(availableOnly) && totalAvailable <= 0) continue;

            results.add(toEventDto(e, tiers));
        }

        if ("price_asc".equalsIgnoreCase(sortBy)) {
            results.sort(Comparator.comparingDouble(m -> (double) m.get("effectiveBasePrice")));
        } else if ("price_desc".equalsIgnoreCase(sortBy)) {
            results.sort((a, b) -> Double.compare((double) b.get("effectiveBasePrice"), (double) a.get("effectiveBasePrice")));
        } else if ("popular".equalsIgnoreCase(sortBy)) {
            results.sort((a, b) -> Integer.compare((int) b.get("popularityScore"), (int) a.get("popularityScore")));
        } else if ("rating".equalsIgnoreCase(sortBy)) {
            results.sort((a, b) -> Double.compare((double) b.get("ratingAvg"), (double) a.get("ratingAvg")));
        }
        return results;
    }

    public Map<String, Object> getEventDetails(Long eventId, User currentUser) {
        Event e = eventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Event not found."));
        List<TicketTier> tiers = tierRepository.findByEventId(eventId);
        List<Seat> seats = seatRepository.findByEventIdOrderByIdAsc(eventId);
        List<Review> reviews = reviewRepository.findByEventIdOrderByCreatedAtDesc(eventId);

        if (currentUser != null) {
            RecentlyViewed rv = recentlyViewedRepository.findByUserIdAndEventId(currentUser.getId(), eventId)
                    .orElse(RecentlyViewed.builder().userId(currentUser.getId()).event(e).build());
            rv.setViewedAt(LocalDateTime.now());
            recentlyViewedRepository.save(rv);
        }

        Map<String, Object> dto = toEventDto(e, tiers);
        dto.put("seats", seats.stream().map(this::toSeatDto).toList());
        dto.put("reviews", reviews.stream().map(r -> Map.of(
                "id", r.getId(),
                "userName", r.getUser().getName(),
                "rating", r.getRating(),
                "comment", r.getComment(),
                "createdAt", r.getCreatedAt().toString()
        )).toList());
        if (currentUser != null) {
            dto.put("wishlisted", wishlistRepository.findByUserIdAndEventId(currentUser.getId(), eventId).isPresent());
        }
        return dto;
    }

    public List<Map<String, Object>> getRecommendations(User user) {
        List<Event> all = eventRepository.findByActiveTrueOrderByEventDateTimeAsc();
        if (user == null) {
            return all.stream()
                    .sorted((a, b) -> Integer.compare(b.getPopularityScore(), a.getPopularityScore()))
                    .limit(4)
                    .map(e -> toEventDto(e, tierRepository.findByEventId(e.getId())))
                    .toList();
        }

        List<Booking> past = bookingRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        List<Long> geminiIds = geminiService.recommendEventIdsWithGemini(user, all, past);

        Set<String> bookedCats = past.stream().map(b -> b.getEvent().getCategory().toLowerCase()).collect(Collectors.toSet());
        String interests = user.getInterests() == null ? "" : user.getInterests().toLowerCase();

        return all.stream()
                .sorted((a, b) -> {
                    int scoreA = scoreEvent(a, user, bookedCats, interests, geminiIds);
                    int scoreB = scoreEvent(b, user, bookedCats, interests, geminiIds);
                    return Integer.compare(scoreB, scoreA);
                })
                .limit(4)
                .map(e -> toEventDto(e, tierRepository.findByEventId(e.getId())))
                .toList();
    }

    private int scoreEvent(Event e, User user, Set<String> bookedCats, String interests, List<Long> geminiIds) {
        int score = e.getPopularityScore();
        if (geminiIds.contains(e.getId())) score += 80;
        if (user.getCity() != null && e.getCity().equalsIgnoreCase(user.getCity())) score += 35;
        if (bookedCats.contains(e.getCategory().toLowerCase())) score += 45;
        if (interests.contains(e.getCategory().toLowerCase())) score += 25;
        return score;
    }

    @Transactional
    public Map<String, Object> addReview(Long eventId, User user, int rating, String comment) {
        if (rating < 1 || rating > 5) throw new IllegalArgumentException("Rating must be between 1 and 5.");
        Event e = eventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Event not found."));
        Review saved = reviewRepository.save(Review.builder()
                .event(e)
                .user(user)
                .rating(rating)
                .comment(comment == null ? "" : comment.trim())
                .createdAt(LocalDateTime.now())
                .build());

        List<Review> all = reviewRepository.findByEventIdOrderByCreatedAtDesc(eventId);
        double avg = all.stream().mapToInt(Review::getRating).average().orElse(4.5);
        e.setRatingAvg(Math.round(avg * 10.0) / 10.0);
        e.setReviewCount(all.size());
        eventRepository.save(e);

        return Map.of(
                "id", saved.getId(),
                "userName", user.getName(),
                "rating", saved.getRating(),
                "comment", saved.getComment(),
                "createdAt", saved.getCreatedAt().toString()
        );
    }

    public List<Map<String, Object>> getRecentlyViewed(Long userId) {
        return recentlyViewedRepository.findTop10ByUserIdOrderByViewedAtDesc(userId)
                .stream()
                .map(rv -> toEventDto(rv.getEvent(), tierRepository.findByEventId(rv.getEvent().getId())))
                .toList();
    }

    public Map<String, Object> toggleWishlist(Long userId, Long eventId) {
        Optional<WishlistItem> existing = wishlistRepository.findByUserIdAndEventId(userId, eventId);
        if (existing.isPresent()) {
            wishlistRepository.delete(existing.get());
            return Map.of("wishlisted", false);
        }
        Event e = eventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Event not found."));
        wishlistRepository.save(WishlistItem.builder().userId(userId).event(e).createdAt(LocalDateTime.now()).build());
        return Map.of("wishlisted", true);
    }

    public List<Map<String, Object>> getWishlist(Long userId) {
        return wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(w -> toEventDto(w.getEvent(), tierRepository.findByEventId(w.getEvent().getId())))
                .toList();
    }

    public Map<String, Object> createPriceAlert(Long userId, Long eventId, double targetPrice) {
        Event e = eventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Event not found."));
        PriceAlert alert = priceAlertRepository.save(PriceAlert.builder()
                .userId(userId)
                .event(e)
                .targetPrice(targetPrice)
                .triggered(false)
                .createdAt(LocalDateTime.now())
                .build());

        double currentPrice = getDiscountedPrice(e, e.getBasePrice());
        if (currentPrice <= targetPrice) {
            alert.setTriggered(true);
            priceAlertRepository.save(alert);
            notificationService.notifyUser(userId, "Price Drop Alert Triggered!",
                    "Ticket price for '" + e.getTitle() + "' is now ₹" + Math.round(currentPrice) + " (your target: ₹" + Math.round(targetPrice) + ").",
                    "PRICE_DROP");
        }
        return Map.of("id", alert.getId(), "targetPrice", targetPrice, "triggered", alert.isTriggered());
    }

    public List<Map<String, Object>> getUserPriceAlerts(Long userId) {
        return priceAlertRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(a -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", a.getId());
                    m.put("eventId", a.getEvent().getId());
                    m.put("eventTitle", a.getEvent().getTitle());
                    m.put("currentPrice", getDiscountedPrice(a.getEvent(), a.getEvent().getBasePrice()));
                    m.put("targetPrice", a.getTargetPrice());
                    m.put("triggered", a.isTriggered());
                    return m;
                }).toList();
    }

    public void evaluatePriceAlertsForEvent(Event event) {
        double currentPrice = getDiscountedPrice(event, event.getBasePrice());
        List<PriceAlert> pending = priceAlertRepository.findByEventIdAndTriggeredFalse(event.getId());
        for (PriceAlert alert : pending) {
            if (currentPrice <= alert.getTargetPrice()) {
                alert.setTriggered(true);
                priceAlertRepository.save(alert);
                notificationService.notifyUser(alert.getUserId(), "Price Drop Alert!",
                        "Good news! '" + event.getTitle() + "' dropped to ₹" + Math.round(currentPrice) + "!", "PRICE_DROP");
            }
        }
    }

    public double getDiscountedPrice(Event e, double originalPrice) {
        if (e.getLastMinuteDealPercent() <= 0) return originalPrice;
        return Math.round(originalPrice * (100.0 - e.getLastMinuteDealPercent()) / 100.0);
    }

    public Map<String, Object> toEventDto(Event e, List<TicketTier> tiers) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("title", e.getTitle());
        m.put("description", e.getDescription());
        m.put("category", e.getCategory());
        m.put("city", e.getCity());
        m.put("venue", e.getVenue());
        m.put("address", e.getAddress());
        m.put("distanceKm", e.getDistanceKm());
        m.put("eventDateTime", e.getEventDateTime() != null ? e.getEventDateTime().toString() : "");
        m.put("imageUrl", e.getImageUrl());
        m.put("basePrice", e.getBasePrice());
        m.put("effectiveBasePrice", getDiscountedPrice(e, e.getBasePrice()));
        m.put("popularityScore", e.getPopularityScore());
        m.put("ratingAvg", e.getRatingAvg());
        m.put("reviewCount", e.getReviewCount());
        m.put("trending", e.isTrending());
        m.put("wheelchairAccessible", e.isWheelchairAccessible());
        m.put("groupRecommended", e.isGroupRecommended());
        m.put("outdoor", e.isOutdoor());
        m.put("weatherAlert", e.getWeatherAlert());
        m.put("parkingInfo", e.getParkingInfo());
        m.put("parkingFee", e.getParkingFee());
        m.put("queueEnabled", e.isQueueEnabled());
        m.put("lastMinuteDealPercent", e.getLastMinuteDealPercent());
        m.put("cancellationFeePercent", e.getCancellationFeePercent());
        m.put("active", e.isActive());

        List<Map<String, Object>> tierDtos = tiers.stream().map(t -> {
            Map<String, Object> tm = new LinkedHashMap<>();
            tm.put("id", t.getId());
            tm.put("name", t.getName());
            tm.put("price", t.getPrice());
            tm.put("effectivePrice", getDiscountedPrice(e, t.getPrice()));
            tm.put("perks", t.getPerks());
            tm.put("totalSeats", t.getTotalSeats());
            tm.put("availableSeats", t.getAvailableSeats());
            return tm;
        }).toList();
        m.put("tiers", tierDtos);
        m.put("totalAvailableSeats", tiers.stream().mapToInt(TicketTier::getAvailableSeats).sum());
        return m;
    }

    public Map<String, Object> toSeatDto(Seat s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("tierId", s.getTier().getId());
        m.put("tierName", s.getTier().getName());
        m.put("seatLabel", s.getSeatLabel());
        m.put("rowLabel", s.getRowLabel());
        m.put("seatNumber", s.getSeatNumber());
        m.put("status", s.getStatus());
        m.put("lockedByUserId", s.getLockedByUserId());
        m.put("lockExpiresAt", s.getLockExpiresAt() != null ? s.getLockExpiresAt().toString() : null);
        return m;
    }
}

