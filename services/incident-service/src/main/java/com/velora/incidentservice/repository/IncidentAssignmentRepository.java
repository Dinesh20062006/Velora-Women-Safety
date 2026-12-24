package com.velora.incidentservice.repository;

import com.velora.incidentservice.entity.IncidentAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IncidentAssignmentRepository extends JpaRepository<IncidentAssignment, String> {
    List<IncidentAssignment> findByIncidentIdOrderByAssignedAtDesc(String incidentId);
    List<IncidentAssignment> findByPoliceOfficerIdOrderByAssignedAtDesc(String policeOfficerId);
}
