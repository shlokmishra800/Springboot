package com.passmaster.controller;

import com.passmaster.entity.User;
import com.passmaster.repository.UserRepository;
import com.passmaster.service.EventService;
import com.passmaster.service.QueueService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final QueueService queueService;
    private final UserRepository userRepository;

    private User resolveUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return null;
        return userRepository.findByEmail(auth.getName()).orElse(null);
    }

    @GetMapping
    public List<Map<String, Object>> listEvents(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Boolean accessibleOnly,
            @RequestParam(required = false) Boolean availableOnly,
            @RequestParam(required = false) Boolean nearbyOnly,
            @RequestParam(required = false) Boolean weekendOnly,
            @RequestParam(required = false) Boolean lastMinuteOnly,
            @RequestParam(required = false) Boolean groupOnly,
            @RequestParam(required = false) String sortBy
    ) {
        return eventService.searchEvents(query, category, city, date, minPrice, maxPrice,
                accessibleOnly, availableOnly, nearbyOnly, weekendOnly, lastMinuteOnly, groupOnly, sortBy);
    }

    @GetMapping("/recommendations")
    public List<Map<String, Object>> getRecommendations(Authentication auth) {
        return eventService.getRecommendations(resolveUser(auth));
    }

    @GetMapping("/recently-viewed")
    public List<Map<String, Object>> getRecentlyViewed(Authentication auth) {
        User u = resolveUser(auth);
        if (u == null) return List.of();
        return eventService.getRecentlyViewed(u.getId());
    }

    @GetMapping("/wishlist")
    public List<Map<String, Object>> getWishlist(Authentication auth) {
        User u = resolveUser(auth);
        if (u == null) throw new SecurityException("Login required.");
        return eventService.getWishlist(u.getId());
    }

    @GetMapping("/price-alerts")
    public List<Map<String, Object>> getPriceAlerts(Authentication auth) {
        User u = resolveUser(auth);
        if (u == null) throw new SecurityException("Login required.");
        return eventService.getUserPriceAlerts(u.getId());
    }

    @GetMapping("/{id}")
    public Map<String, Object> getEventDetails(@PathVariable Long id, Authentication auth) {
        return eventService.getEventDetails(id, resolveUser(auth));
    }

    @PostMapping("/{id}/reviews")
    public Map<String, Object> addReview(@PathVariable Long id, Authentication auth, @RequestBody Map<String, Object> req) {
        User u = resolveUser(auth);
        if (u == null) throw new SecurityException("Login required.");
        int rating = Integer.parseInt(req.get("rating").toString());
        String comment = String.valueOf(req.getOrDefault("comment", ""));
        return eventService.addReview(id, u, rating, comment);
    }

    @PostMapping("/{id}/wishlist")
    public Map<String, Object> toggleWishlist(@PathVariable Long id, Authentication auth) {
        User u = resolveUser(auth);
        if (u == null) throw new SecurityException("Login required.");
        return eventService.toggleWishlist(u.getId(), id);
    }

    @PostMapping("/{id}/price-alert")
    public Map<String, Object> createPriceAlert(@PathVariable Long id, Authentication auth, @RequestBody Map<String, Object> req) {
        User u = resolveUser(auth);
        if (u == null) throw new SecurityException("Login required.");
        double targetPrice = Double.parseDouble(req.get("targetPrice").toString());
        return eventService.createPriceAlert(u.getId(), id, targetPrice);
    }

    @PostMapping("/{id}/queue")
    public Map<String, Object> joinOrCheckQueue(@PathVariable Long id, Authentication auth) {
        User u = resolveUser(auth);
        if (u == null) throw new SecurityException("Login required.");
        return queueService.joinOrCheckQueue(id, u.getId());
    }
}

