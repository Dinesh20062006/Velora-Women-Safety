package com.velora.incidentservice.repository;

import com.velora.incidentservice.entity.InvestigationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InvestigationRecordRepository extends JpaRepository<InvestigationRecord, String> {
    List<InvestigationRecord> findByIncidentIdOrderByCreatedAtDesc(String incidentId);
    List<InvestigationRecord> findByPoliceOfficerIdOrderByCreatedAtDesc(String policeOfficerId);
}
