package com.velora.userservice.repository;

import com.velora.userservice.entity.EmergencyContact;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EmergencyContactRepository extends JpaRepository<EmergencyContact, String> {
    List<EmergencyContact> findByUserPhoneOrderByCreatedAtAsc(String phone);
    Optional<EmergencyContact> findByIdAndUserPhone(String id, String phone);
}
