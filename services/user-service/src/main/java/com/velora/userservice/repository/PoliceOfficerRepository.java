package com.velora.userservice.repository;

import com.velora.userservice.entity.PoliceOfficer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PoliceOfficerRepository extends JpaRepository<PoliceOfficer, String> {
    Optional<PoliceOfficer> findByOfficialPoliceIdIgnoreCase(String officialPoliceId);
    Optional<PoliceOfficer> findByUserPhone(String phone);
    List<PoliceOfficer> findAllByOrderByCreatedAtDesc();
}
