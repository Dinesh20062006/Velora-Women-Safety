package com.velora.sosservice.repository;

import com.velora.sosservice.entity.SOSRequest;
import com.velora.sosservice.entity.SosStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SosRequestRepository extends JpaRepository<SOSRequest, String> {
    List<SOSRequest> findAllByOrderByCreatedAtDesc();
    List<SOSRequest> findByPhoneOrderByCreatedAtDesc(String phone);
    List<SOSRequest> findByAssignedOfficerIdAndAuthorizedForPoliceTrueOrderByCreatedAtDesc(String officerId);
    Optional<SOSRequest> findTopByPhoneAndStatusInOrderByCreatedAtDesc(String phone, Collection<SosStatus> statuses);
}
