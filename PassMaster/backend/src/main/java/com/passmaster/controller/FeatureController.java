package com.passmaster.controller;

import com.passmaster.entity.Notification;
import com.passmaster.entity.User;
import com.passmaster.repository.UserRepository;
import com.passmaster.service.GeminiService;
import com.passmaster.service.NotificationService;
import com.passmaster.service.ResaleService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class FeatureController {

    private final NotificationService notificationService;
    private final ResaleService resaleService;
    private final GeminiService geminiService;
    private final UserRepository userRepository;

    private User resolveUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return null;
        return userRepository.findByEmail(auth.getName()).orElse(null);
    }

    @GetMapping("/api/notifications")
    public List<Notification> getNotifications(Authentication auth) {
        User u = resolveUser(auth);
        if (u == null) throw new SecurityException("Login required.");
        return notificationService.getUserNotifications(u.getId());
    }

    @PostMapping("/api/notifications/read-all")
    public Map<String, String> markAllRead(Authentication auth) {
        User u = resolveUser(auth);
        if (u == null) throw new SecurityException("Login required.");
        notificationService.markAllRead(u.getId());
        return Map.of("status", "ok");
    }

    @GetMapping("/api/resale")
    public List<Map<String, Object>> listResale() {
        return resaleService.getActiveListings();
    }

    @PostMapping("/api/resale/list")
    public Map<String, Object> createResale(Authentication auth, @RequestBody Map<String, Object> req) {
        User u = resolveUser(auth);
        if (u == null) throw new SecurityException("Login required.");
        Long bookingId = Long.parseLong(req.get("bookingId").toString());
        double price = Double.parseDouble(req.get("resalePrice").toString());
        return resaleService.listTicketForResale(bookingId, u, price);
    }

    @PostMapping("/api/resale/{id}/buy")
    public Map<String, Object> buyResale(@PathVariable Long id, Authentication auth) {
        User u = resolveUser(auth);
        if (u == null) throw new SecurityException("Login required.");
        return resaleService.buyResaleTicket(id, u);
    }

    @PostMapping("/api/chatbot/ask")
    public Map<String, String> askChatbot(Authentication auth, @RequestBody Map<String, String> req) {
        String reply = geminiService.askSupportBot(req.get("message"), resolveUser(auth));
        return Map.of("reply", reply);
    }
}

