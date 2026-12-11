package com.passmaster.controller;

import com.passmaster.entity.Coupon;
import com.passmaster.entity.FraudAlert;
import com.passmaster.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/analytics")
    public Map<String, Object> analytics() {
        return adminService.getAnalytics();
    }

    @GetMapping("/users")
    public List<Map<String, Object>> users() {
        return adminService.listUsers();
    }

    @PostMapping("/users/{id}/toggle-block")
    public Map<String, Object> toggleBlock(@PathVariable Long id) {
        return adminService.toggleBlockUser(id);
    }

    @PostMapping("/events")
    public Map<String, Object> createEvent(@RequestBody Map<String, Object> req) {
        return adminService.createOrUpdateEvent(null, req);
    }

    @PutMapping("/events/{id}")
    public Map<String, Object> updateEvent(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        return adminService.createOrUpdateEvent(id, req);
    }

    @DeleteMapping("/events/{id}")
    public Map<String, String> deleteEvent(@PathVariable Long id) {
        adminService.deleteEvent(id);
        return Map.of("status", "deleted");
    }

    @PutMapping("/tiers/{id}")
    public Map<String, Object> updateTier(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        return adminService.updateTierPrice(id, Double.parseDouble(req.get("price").toString()));
    }

    @GetMapping("/bookings")
    public List<Map<String, Object>> bookings() {
        return adminService.listAllBookings();
    }

    @GetMapping("/payments")
    public List<Map<String, Object>> payments() {
        return adminService.listAllPayments();
    }

    @GetMapping("/refunds")
    public List<Map<String, Object>> refunds() {
        return adminService.listAllRefunds();
    }

    @PostMapping("/refunds/{id}")
    public Map<String, Object> processRefund(@PathVariable Long id, @RequestBody Map<String, String> req) {
        return adminService.processRefund(id, req.getOrDefault("status", "PROCESSED"));
    }

    @GetMapping("/coupons")
    public List<Coupon> coupons() {
        return adminService.listCoupons();
    }

    @PostMapping("/coupons")
    public Coupon createCoupon(@RequestBody Map<String, Object> req) {
        return adminService.createCoupon(req);
    }

    @PostMapping("/coupons/{id}/toggle")
    public Coupon toggleCoupon(@PathVariable Long id) {
        return adminService.toggleCoupon(id);
    }

    @PostMapping("/verify-qr")
    public Map<String, Object> verifyQr(@RequestBody Map<String, Object> req) {
        String code = String.valueOf(req.getOrDefault("code", ""));
        boolean checkIn = Boolean.TRUE.equals(req.get("checkIn"));
        return adminService.verifyAndCheckInQr(code, checkIn);
    }

    @GetMapping("/fraud-alerts")
    public List<FraudAlert> fraudAlerts() {
        return adminService.listFraudAlerts();
    }

    @PostMapping("/fraud-alerts/{id}/resolve")
    public FraudAlert resolveFraudAlert(@PathVariable Long id) {
        return adminService.resolveFraudAlert(id);
    }
}

