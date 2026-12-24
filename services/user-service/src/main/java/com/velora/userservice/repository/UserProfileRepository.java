package com.velora.userservice.repository;

import com.velora.userservice.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserProfileRepository extends JpaRepository<UserProfile, String> {
    Optional<UserProfile> findByPhone(String phone);
    Optional<UserProfile> findByEmailIgnoreCase(String email);
}
