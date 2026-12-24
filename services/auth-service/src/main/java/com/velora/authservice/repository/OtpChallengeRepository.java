package com.velora.authservice.repository;

import com.velora.authservice.entity.OtpChallenge;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface OtpChallengeRepository extends JpaRepository<OtpChallenge, String> {
    Optional<OtpChallenge> findTopByPhoneOrderByCreatedAtDesc(String phone);
}
