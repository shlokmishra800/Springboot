package com.passmaster.controller;

import com.passmaster.entity.User;
import com.passmaster.repository.UserRepository;
import com.passmaster.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final UserRepository userRepository;

    private User getUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new SecurityException("User not found."));
    }

    @PostMapping("/create-order")
    public Map<String, Object> createOrder(Authentication auth, @RequestBody Map<String, Object> req) {
        Long bookingId = Long.parseLong(req.get("bookingId").toString());
        String method = req.get("method") != null ? req.get("method").toString() : "UPI";
        return paymentService.createOrder(bookingId, method, getUser(auth));
    }

    @PostMapping("/verify")
    public Map<String, Object> verifyPayment(Authentication auth, @RequestBody Map<String, Object> req) {
        return paymentService.verifyOrCompletePayment(req, getUser(auth));
    }
}

