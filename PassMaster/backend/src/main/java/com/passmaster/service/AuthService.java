package com.passmaster.service;

import com.passmaster.entity.User;
import com.passmaster.repository.UserRepository;
import com.passmaster.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final NotificationService notificationService;

    @Value("${app.google.client-id:}")
    private String googleClientId;

    public Map<String, Object> register(Map<String, String> req) {
        String name = trim(req.get("name"));
        String email = trim(req.get("email")).toLowerCase();
        String password = req.get("password");
        String phone = trim(req.get("phone"));
        String city = trim(req.getOrDefault("city", "Mumbai"));
        String referralUsed = trim(req.get("referralCode")).toUpperCase();

        if (name.isEmpty() || email.isEmpty() || password == null || password.length() < 6) {
            throw new IllegalArgumentException("Name, valid email, and password (min 6 chars) are required.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        User user = User.builder()
                .name(name)
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .phone(phone)
                .city(city)
                .role("USER")
                .blocked(false)
                .provider("LOCAL")
                .preferredLanguage("en")
                .interests("Concert,Sports,Comedy")
                .referralCode(generateReferralCode(name))
                .walletBalance(0.0)
                .rewardPoints(50)
                .createdAt(LocalDateTime.now())
                .build();

        if (!referralUsed.isEmpty()) {
            userRepository.findByReferralCode(referralUsed).ifPresent(referrer -> {
                user.setReferredBy(referralUsed);
                user.setWalletBalance(user.getWalletBalance() + 100.0);
                user.setRewardPoints(user.getRewardPoints() + 50);
                referrer.setWalletBalance(referrer.getWalletBalance() + 100.0);
                referrer.setRewardPoints(referrer.getRewardPoints() + 100);
                userRepository.save(referrer);
                notificationService.notifyUser(referrer.getId(), "Referral Bonus Credited",
                        "Your friend " + name + " joined PassMaster! ₹100 added to your wallet.", "SYSTEM");
            });
        }

        User saved = userRepository.save(user);
        notificationService.notifyUser(saved.getId(), "Welcome to PassMaster",
                "Your account is active. You received 50 reward points!", "SYSTEM");

        return buildAuthResponse(saved);
    }

    public Map<String, Object> login(Map<String, String> req) {
        String email = trim(req.get("email")).toLowerCase();
        String password = req.get("password");
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password."));

        if (user.isBlocked()) {
            throw new SecurityException("Your account has been blocked by an administrator.");
        }
        if (!passwordEncoder.matches(password != null ? password : "", user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password.");
        }
        return buildAuthResponse(user);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> googleLogin(Map<String, String> req) {
        String email = trim(req.get("email")).toLowerCase();
        String name = trim(req.get("name"));
        String idToken = trim(req.get("idToken"));

        if (!googleClientId.isEmpty() && !idToken.isEmpty()) {
            try {
                RestTemplate rt = new RestTemplate();
                Map<String, Object> info = rt.getForObject(
                        "https://oauth2.googleapis.com/tokeninfo?id_token=" + idToken, Map.class);
                if (info != null && info.get("email") != null) {
                    email = info.get("email").toString().toLowerCase();
                    name = info.getOrDefault("name", email.split("@")[0]).toString();
                }
            } catch (Exception e) {
                throw new IllegalArgumentException("Google token verification failed.");
            }
        }

        if (email.isEmpty()) {
            email = "google.guest@passmaster.in";
            name = name.isEmpty() ? "Google Guest" : name;
        }
        final String finalEmail = email;
        final String finalName = name.isEmpty() ? email.split("@")[0] : name;

        User user = userRepository.findByEmail(finalEmail).orElseGet(() -> userRepository.save(User.builder()
                .name(finalName)
                .email(finalEmail)
                .passwordHash(passwordEncoder.encode(UUID.randomUUID().toString()))
                .phone("9999999999")
                .city("Mumbai")
                .role("USER")
                .blocked(false)
                .provider("GOOGLE")
                .preferredLanguage("en")
                .interests("Concert,Sports,Tech")
                .referralCode(generateReferralCode(finalName))
                .walletBalance(100.0)
                .rewardPoints(50)
                .createdAt(LocalDateTime.now())
                .build()));

        if (user.isBlocked()) {
            throw new SecurityException("Your account has been blocked by an administrator.");
        }
        return buildAuthResponse(user);
    }

    public Map<String, Object> forgotPassword(String emailRaw) {
        String email = trim(emailRaw).toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("No account found with that email."));
        String code = String.valueOf(100000 + new Random().nextInt(900000));
        user.setResetToken(code);
        user.setResetTokenExpiry(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);

        return Map.of(
                "message", "Password reset code generated (valid for 15 minutes).",
                "demoResetCode", code
        );
    }

    public Map<String, Object> resetPassword(Map<String, String> req) {
        String email = trim(req.get("email")).toLowerCase();
        String token = trim(req.get("token"));
        String newPassword = req.get("newPassword");

        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("New password must be at least 6 characters.");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (user.getResetToken() == null || !user.getResetToken().equals(token)
                || user.getResetTokenExpiry() == null || user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Invalid or expired reset code.");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);
        return Map.of("message", "Password reset successful. You can now log in.");
    }

    public Map<String, Object> getProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        return sanitizeUser(user);
    }

    public Map<String, Object> updateProfile(String email, Map<String, String> req) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (req.containsKey("name") && !trim(req.get("name")).isEmpty()) user.setName(trim(req.get("name")));
        if (req.containsKey("phone")) user.setPhone(trim(req.get("phone")));
        if (req.containsKey("city") && !trim(req.get("city")).isEmpty()) user.setCity(trim(req.get("city")));
        if (req.containsKey("preferredLanguage")) user.setPreferredLanguage(trim(req.get("preferredLanguage")));
        if (req.containsKey("interests")) user.setInterests(trim(req.get("interests")));

        return sanitizeUser(userRepository.save(user));
    }

    private Map<String, Object> buildAuthResponse(User user) {
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole(), user.getId());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("token", token);
        res.put("user", sanitizeUser(user));
        return res;
    }

    public Map<String, Object> sanitizeUser(User u) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", u.getId());
        map.put("name", u.getName());
        map.put("email", u.getEmail());
        map.put("phone", u.getPhone() != null ? u.getPhone() : "");
        map.put("city", u.getCity() != null ? u.getCity() : "Mumbai");
        map.put("role", u.getRole());
        map.put("blocked", u.isBlocked());
        map.put("provider", u.getProvider());
        map.put("preferredLanguage", u.getPreferredLanguage());
        map.put("interests", u.getInterests() != null ? u.getInterests() : "");
        map.put("referralCode", u.getReferralCode());
        map.put("walletBalance", u.getWalletBalance());
        map.put("rewardPoints", u.getRewardPoints());
        return map;
    }

    private String generateReferralCode(String name) {
        String prefix = name.replaceAll("[^A-Za-z]", "").toUpperCase();
        if (prefix.length() > 4) prefix = prefix.substring(0, 4);
        if (prefix.isEmpty()) prefix = "PASS";
        return prefix + (1000 + new Random().nextInt(9000));
    }

    private String trim(String v) {
        return v == null ? "" : v.trim();
    }
}

