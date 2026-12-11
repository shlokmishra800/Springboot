package com.passmaster.repository;

import com.passmaster.entity.FraudAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, Long> {
    List<FraudAlert> findAllByOrderByCreatedAtDesc();
}

