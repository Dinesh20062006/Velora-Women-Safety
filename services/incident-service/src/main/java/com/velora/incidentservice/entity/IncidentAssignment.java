package com.velora.incidentservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "incident_assignments", indexes = {
        @Index(name = "idx_assign_incident", columnList = "incident_id"),
        @Index(name = "idx_assign_officer", columnList = "policeOfficerId")
})
public class IncidentAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;

    @Column(nullable = false, length = 36)
    private String policeOfficerId;

    @Column(nullable = false, length = 64)
    private String officialPoliceId;

    @Column(nullable = false, length = 120)
    private String officerName;

    @Column(nullable = false, length = 64)
    private String assignedBy;

    @Column(nullable = false)
    private Instant assignedAt = Instant.now();

    @Column(nullable = false, length = 32)
    private String assignmentStatus = "ASSIGNED";

    public String getId() { return id; }
    public Incident getIncident() { return incident; }
    public void setIncident(Incident incident) { this.incident = incident; }
    public String getPoliceOfficerId() { return policeOfficerId; }
    public void setPoliceOfficerId(String policeOfficerId) { this.policeOfficerId = policeOfficerId; }
    public String getOfficialPoliceId() { return officialPoliceId; }
    public void setOfficialPoliceId(String officialPoliceId) { this.officialPoliceId = officialPoliceId; }
    public String getOfficerName() { return officerName; }
    public void setOfficerName(String officerName) { this.officerName = officerName; }
    public String getAssignedBy() { return assignedBy; }
    public void setAssignedBy(String assignedBy) { this.assignedBy = assignedBy; }
    public Instant getAssignedAt() { return assignedAt; }
    public void setAssignedAt(Instant assignedAt) { this.assignedAt = assignedAt; }
    public String getAssignmentStatus() { return assignmentStatus; }
    public void setAssignmentStatus(String assignmentStatus) { this.assignmentStatus = assignmentStatus; }
}
