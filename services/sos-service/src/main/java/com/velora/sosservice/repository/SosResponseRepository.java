package com.velora.sosservice.repository;

import com.velora.sosservice.entity.SOSResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SosResponseRepository extends JpaRepository<SOSResponse, String> {
    List<SOSResponse> findBySosIdOrderByUpdatedAtDesc(String sosId);
    List<SOSResponse> findByPoliceOfficerIdOrderByUpdatedAtDesc(String policeOfficerId);
}
