package com.passmaster.config;

import com.passmaster.entity.*;
import com.passmaster.repository.*;
import com.passmaster.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final CouponRepository couponRepository;
    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminService adminService;

    @Override
    public void run(String... args) {
        User admin = userRepository.findByEmail("admin@passmaster.in").orElseGet(() -> userRepository.save(User.builder()
                .name("PassMaster Admin")
                .email("admin@passmaster.in")
                .passwordHash(passwordEncoder.encode("admin123"))
                .phone("9876543210")
                .city("Mumbai")
                .role("ADMIN")
                .blocked(false)
                .provider("LOCAL")
                .preferredLanguage("en")
                .interests("Concert,Sports,Tech")
                .referralCode("ADMIN100")
                .walletBalance(500.0)
                .rewardPoints(500)
                .createdAt(LocalDateTime.now())
                .build()));

        User demoUser = userRepository.findByEmail("demo@passmaster.in").orElseGet(() -> userRepository.save(User.builder()
                .name("Demo")
                .email("demo@passmaster.in")
                .passwordHash(passwordEncoder.encode("demo123"))
                .phone("9123456789")
                .city("Mumbai")
                .role("USER")
                .blocked(false)
                .provider("LOCAL")
                .preferredLanguage("en")
                .interests("Sports,Concert,Comedy")
                .referralCode("AARA2026")
                .walletBalance(350.0)
                .rewardPoints(180)
                .createdAt(LocalDateTime.now())
                .build()));

        if ("Aarav Sharma".equals(demoUser.getName())) {
            demoUser.setName("Demo");
            demoUser = userRepository.save(demoUser);
        }

        if (couponRepository.count() == 0) {
            couponRepository.saveAll(List.of(
                    Coupon.builder().code("PASS10").description("10% off up to ₹250 on orders above ₹400")
                            .discountPercent(10).maxDiscount(250).minOrderAmount(400).active(true)
                            .expiresAt(LocalDateTime.now().plusMonths(6)).build(),
                    Coupon.builder().code("VIP20").description("20% off up to ₹500 on orders above ₹1000")
                            .discountPercent(20).maxDiscount(500).minOrderAmount(1000).active(true)
                            .expiresAt(LocalDateTime.now().plusMonths(6)).build(),
                    Coupon.builder().code("WELCOME15").description("15% welcome discount up to ₹200")
                            .discountPercent(15).maxDiscount(200).minOrderAmount(250).active(true)
                            .expiresAt(LocalDateTime.now().plusMonths(6)).build()
            ));
        }

        if (eventRepository.count() == 0) {
            Event e1 = eventRepository.save(Event.builder()
                    .title("India vs Australia T20 Night Clash")
                    .description("High-voltage floodlit T20 international showdown featuring world-class batting and death bowling under the Mumbai skyline.")
                    .category("Sports").city("Mumbai").venue("Wankhede Stadium")
                    .address("D Road, Churchgate, Mumbai").distanceKm(3.2)
                    .eventDateTime(LocalDateTime.now().plusDays(3).withHour(19).withMinute(30))
                    .basePrice(299).popularityScore(95).ratingAvg(4.9).reviewCount(2)
                    .trending(true).wheelchairAccessible(true).groupRecommended(true).outdoor(true)
                    .weatherAlert("Clear evening expected (26°C, light breeze). Bring light cap.")
                    .parkingInfo("Gate 4 Multi-Level Parking (180 slots available)").parkingFee(150)
                    .queueEnabled(true).lastMinuteDealPercent(0).cancellationFeePercent(15).active(true)
                    .createdAt(LocalDateTime.now()).build());
            adminService.createStandardTiersAndSeats(e1, 299, 599, 999, 1499);

            Event e2 = eventRepository.save(Event.builder()
                    .title("Arijit & Friends Acoustic Arena")
                    .description("An unforgettable live symphonic concert with 30-piece orchestra, classic hits, and unplugged medleys.")
                    .category("Concert").city("Mumbai").venue("Jio World Garden")
                    .address("BKC, Bandra East, Mumbai").distanceKm(4.5)
                    .eventDateTime(LocalDateTime.now().plusDays(5).withHour(20).withMinute(0))
                    .basePrice(499).popularityScore(92).ratingAvg(4.8).reviewCount(1)
                    .trending(true).wheelchairAccessible(true).groupRecommended(true).outdoor(true)
                    .weatherAlert("Mild humidity (27°C). Outdoor mist fans active.")
                    .parkingInfo("BKC Underground Lot B2 (320 slots available)").parkingFee(120)
                    .queueEnabled(false).lastMinuteDealPercent(10).cancellationFeePercent(10).active(true)
                    .createdAt(LocalDateTime.now()).build());
            adminService.createStandardTiersAndSeats(e2, 499, 899, 1499, 2499);

            Event e3 = eventRepository.save(Event.builder()
                    .title("Midnight Standup Comedy Showcase")
                    .description("Five headline comedians testing brand-new observational and crowd-work specials in an intimate club setting.")
                    .category("Comedy").city("Bengaluru").venue("Indiranagar Laugh House")
                    .address("100 Feet Road, Indiranagar, Bengaluru").distanceKm(2.1)
                    .eventDateTime(LocalDateTime.now().plusDays(1).withHour(21).withMinute(0))
                    .basePrice(299).popularityScore(84).ratingAvg(4.7).reviewCount(1)
                    .trending(true).wheelchairAccessible(true).groupRecommended(true).outdoor(false)
                    .weatherAlert(null)
                    .parkingInfo("Valet & Street Annex Parking (45 slots)").parkingFee(80)
                    .queueEnabled(false).lastMinuteDealPercent(25).cancellationFeePercent(20).active(true)
                    .createdAt(LocalDateTime.now()).build());
            adminService.createStandardTiersAndSeats(e3, 299, 499, 799, 1199);

            Event e4 = eventRepository.save(Event.builder()
                    .title("DevSummit India 2026: AI & Cloud")
                    .description("Full-day engineering conference with live system architecture talks, Spring Boot + AI workshops, and networking.")
                    .category("Tech").city("Delhi").venue("Bharat Mandapam Hall 3")
                    .address("Pragati Maidan, New Delhi").distanceKm(6.4)
                    .eventDateTime(LocalDateTime.now().plusDays(9).withHour(10).withMinute(0))
                    .basePrice(399).popularityScore(78).ratingAvg(4.6).reviewCount(0)
                    .trending(false).wheelchairAccessible(true).groupRecommended(false).outdoor(false)
                    .weatherAlert(null)
                    .parkingInfo("Basement Gate 2 EV & Car Parking (400 slots)").parkingFee(100)
                    .queueEnabled(false).lastMinuteDealPercent(0).cancellationFeePercent(10).active(true)
                    .createdAt(LocalDateTime.now()).build());
            adminService.createStandardTiersAndSeats(e4, 399, 799, 1299, 1999);

            Event e5 = eventRepository.save(Event.builder()
                    .title("The Royal Stage: Classic Drama")
                    .description("Critically acclaimed contemporary theater production with live sound design and revolving stage craft.")
                    .category("Theater").city("Mumbai").venue("NCPA Tata Theatre")
                    .address("Nariman Point, Mumbai").distanceKm(4.8)
                    .eventDateTime(LocalDateTime.now().plusDays(2).withHour(18).withMinute(30))
                    .basePrice(349).popularityScore(73).ratingAvg(4.8).reviewCount(0)
                    .trending(false).wheelchairAccessible(true).groupRecommended(false).outdoor(false)
                    .weatherAlert(null)
                    .parkingInfo("NCPA Member & Public Garage (90 slots)").parkingFee(100)
                    .queueEnabled(false).lastMinuteDealPercent(15).cancellationFeePercent(15).active(true)
                    .createdAt(LocalDateTime.now()).build());
            adminService.createStandardTiersAndSeats(e5, 349, 649, 999, 1499);

            Event e6 = eventRepository.save(Event.builder()
                    .title("IMAX Premier: Midnight Horizon")
                    .description("Special 70mm IMAX director-cut screening with Dolby Atmos sound and collectible commemorative pass.")
                    .category("Movie").city("Pune").venue("Phoenix IMAX Arena")
                    .address("Viman Nagar, Pune").distanceKm(3.9)
                    .eventDateTime(LocalDateTime.now().plusDays(4).withHour(20).withMinute(15))
                    .basePrice(299).popularityScore(88).ratingAvg(4.7).reviewCount(0)
                    .trending(true).wheelchairAccessible(false).groupRecommended(true).outdoor(false)
                    .weatherAlert(null)
                    .parkingInfo("Mall Level P1-P3 (500+ slots)").parkingFee(60)
                    .queueEnabled(false).lastMinuteDealPercent(0).cancellationFeePercent(15).active(true)
                    .createdAt(LocalDateTime.now()).build());
            adminService.createStandardTiersAndSeats(e6, 299, 499, 799, 1199);

            reviewRepository.saveAll(List.of(
                    Review.builder().event(e1).user(demoUser).rating(5)
                            .comment("Electric stadium atmosphere and smooth QR scan at Gate 3!").createdAt(LocalDateTime.now().minusDays(1)).build(),
                    Review.builder().event(e2).user(admin).rating(5)
                            .comment("Crystal clear acoustics and well-organized Gold seating.").createdAt(LocalDateTime.now().minusDays(2)).build(),
                    Review.builder().event(e3).user(demoUser).rating(5)
                            .comment("Non-stop laughs, great group seating arrangement.").createdAt(LocalDateTime.now().minusDays(1)).build()
            ));

            if (bookingRepository.count() == 0) {
                bookingRepository.save(Booking.builder()
                        .bookingCode("PM-DEMO01")
                        .user(demoUser)
                        .event(e1)
                        .tierName("Gold")
                        .seatLabels("G-1, G-2")
                        .seatIds("")
                        .quantity(2)
                        .ticketSubtotal(1198)
                        .convenienceFee(79.9)
                        .discountAmount(0)
                        .totalAmount(1277.9)
                        .status("CONFIRMED")
                        .checkedIn(false)
                        .qrToken("QR-DEMO1234567890AB")
                        .groupBooking(true)
                        .splitEnabled(false)
                        .createdAt(LocalDateTime.now().minusDays(1))
                        .build());

                notificationRepository.save(Notification.builder()
                        .userId(demoUser.getId())
                        .title("Welcome to PassMaster")
                        .message("Your sample booking PM-DEMO01 is ready in My Bookings with scannable QR & PDF export.")
                        .type("BOOKING")
                        .isRead(false)
                        .createdAt(LocalDateTime.now())
                        .build());
            }
        }
    }
}

