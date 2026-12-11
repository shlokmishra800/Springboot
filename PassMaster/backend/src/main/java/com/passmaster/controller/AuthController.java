package com.passmaster.controller;

import com.passmaster.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/api/auth/signup")
    public Map<String, Object> signup(@RequestBody Map<String, String> req) {
        return authService.register(req);
    }

    @PostMapping("/api/auth/login")
    public Map<String, Object> login(@RequestBody Map<String, String> req) {
        return authService.login(req);
    }

    @PostMapping("/api/auth/google")
    public Map<String, Object> googleLogin(@RequestBody Map<String, String> req) {
        return authService.googleLogin(req);
    }

    @PostMapping("/api/auth/forgot-password")
    public Map<String, Object> forgotPassword(@RequestBody Map<String, String> req) {
        return authService.forgotPassword(req.get("email"));
    }

    @PostMapping("/api/auth/reset-password")
    public Map<String, Object> resetPassword(@RequestBody Map<String, String> req) {
        return authService.resetPassword(req);
    }

    @GetMapping("/api/user/profile")
    public Map<String, Object> getProfile(Authentication auth) {
        return authService.getProfile(auth.getName());
    }

    @PutMapping("/api/user/profile")
    public Map<String, Object> updateProfile(Authentication auth, @RequestBody Map<String, String> req) {
        return authService.updateProfile(auth.getName(), req);
    }
}

