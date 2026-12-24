package com.velora.incidentservice.repository;

import com.velora.incidentservice.entity.IncidentAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidentAttachmentRepository extends JpaRepository<IncidentAttachment, String> {
}
