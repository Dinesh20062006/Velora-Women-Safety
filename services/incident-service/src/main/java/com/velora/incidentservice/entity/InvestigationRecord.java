package com.velora.incidentservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "investigation_records", indexes = @Index(name = "idx_inv_incident", columnList = "incident_id,createdAt"))
public class InvestigationRecord {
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

    @Column(nullable = false, length = 255)
    private String actionDescription;

    @Column(length = 2000)
    private String notes = "";

    @Column(length = 40)
    private String previousStatus;

    @Column(length = 40)
    private String newStatus;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public Incident getIncident() { return incident; }
    public void setIncident(Incident incident) { this.incident = incident; }
    public String getPoliceOfficerId() { return policeOfficerId; }
    public void setPoliceOfficerId(String policeOfficerId) { this.policeOfficerId = policeOfficerId; }
    public String getOfficialPoliceId() { return officialPoliceId; }
    public void setOfficialPoliceId(String officialPoliceId) { this.officialPoliceId = officialPoliceId; }
    public String getActionDescription() { return actionDescription; }
    public void setActionDescription(String actionDescription) { this.actionDescription = actionDescription; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getPreviousStatus() { return previousStatus; }
    public void setPreviousStatus(String previousStatus) { this.previousStatus = previousStatus; }
    public String getNewStatus() { return newStatus; }
    public void setNewStatus(String newStatus) { this.newStatus = newStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
