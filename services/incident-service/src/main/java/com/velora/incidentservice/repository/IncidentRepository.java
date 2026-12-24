package com.velora.incidentservice.repository;

import com.velora.incidentservice.entity.Incident;
import com.velora.incidentservice.entity.IncidentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, String> {
    List<Incident> findAllByOrderByCreatedAtDesc();
    List<Incident> findByStatusOrderByCreatedAtDesc(IncidentStatus status);
    List<Incident> findByReporterPhoneOrderByCreatedAtDesc(String reporterPhone);
    List<Incident> findByReporterPhoneAndStatusOrderByCreatedAtDesc(String reporterPhone, IncidentStatus status);
    List<Incident> findByAssignedOfficerIdOrderByCreatedAtDesc(String assignedOfficerId);
    Optional<Incident> findByTrackingId(String trackingId);
}
