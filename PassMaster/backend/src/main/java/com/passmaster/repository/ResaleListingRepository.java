package com.passmaster.repository;

import com.passmaster.entity.ResaleListing;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ResaleListingRepository extends JpaRepository<ResaleListing, Long> {
    List<ResaleListing> findByStatusOrderByCreatedAtDesc(String status);
    List<ResaleListing> findBySellerUserIdOrderByCreatedAtDesc(Long sellerUserId);
}

