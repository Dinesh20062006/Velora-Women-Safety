package com.velora.incidentservice.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "incidents", indexes = {
        @Index(name = "idx_inc_status", columnList = "status"),
        @Index(name = "idx_inc_reporter", columnList = "reporterPhone"),
        @Index(name = "idx_inc_officer", columnList = "assignedOfficerId")
})
public class Incident {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true, length = 32)
    private String trackingId;

    @Column(length = 32)
    private String reporterPhone = "";

    @Column(nullable = false, length = 48)
    private String category = "INFRASTRUCTURE";

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, length = 255)
    private String location = "Unspecified";

    private Double latitude;
    private Double longitude;

    @Column(nullable = false, length = 24)
    private String severity = "MEDIUM";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private IncidentStatus status = IncidentStatus.SUBMITTED;

    @Column(length = 1000)
    private String adminNotes = "";

    @Column(nullable = false)
    private boolean policeAccepted = false;

    @Column(length = 16)
    private String zone = "";

    @Column(length = 500)
    private String zoneNotes = "";

    @Column(length = 36)
    private String assignedOfficerId;

    @Column(length = 64)
    private String assignedOfficialPoliceId;

    @Column(length = 120)
    private String assignedOfficerName;

    @Column(length = 32)
    private String assignedOfficerPhone;

    @OneToMany(mappedBy = "incident", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<IncidentAttachment> attachments = new ArrayList<>();

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public String getTrackingId() { return trackingId; }
    public void setTrackingId(String trackingId) { this.trackingId = trackingId; }
    public String getReporterPhone() { return reporterPhone; }
    public void setReporterPhone(String reporterPhone) { this.reporterPhone = reporterPhone; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public IncidentStatus getStatus() { return status; }
    public void setStatus(IncidentStatus status) { this.status = status; }
    public String getAdminNotes() { return adminNotes; }
    public void setAdminNotes(String adminNotes) { this.adminNotes = adminNotes; }
    public boolean isPoliceAccepted() { return policeAccepted; }
    public void setPoliceAccepted(boolean policeAccepted) { this.policeAccepted = policeAccepted; }
    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }
    public String getZoneNotes() { return zoneNotes; }
    public void setZoneNotes(String zoneNotes) { this.zoneNotes = zoneNotes; }
    public String getAssignedOfficerId() { return assignedOfficerId; }
    public void setAssignedOfficerId(String assignedOfficerId) { this.assignedOfficerId = assignedOfficerId; }
    public String getAssignedOfficialPoliceId() { return assignedOfficialPoliceId; }
    public void setAssignedOfficialPoliceId(String assignedOfficialPoliceId) { this.assignedOfficialPoliceId = assignedOfficialPoliceId; }
    public String getAssignedOfficerName() { return assignedOfficerName; }
    public void setAssignedOfficerName(String assignedOfficerName) { this.assignedOfficerName = assignedOfficerName; }
    public String getAssignedOfficerPhone() { return assignedOfficerPhone; }
    public void setAssignedOfficerPhone(String assignedOfficerPhone) { this.assignedOfficerPhone = assignedOfficerPhone; }
    public List<IncidentAttachment> getAttachments() { return attachments; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
