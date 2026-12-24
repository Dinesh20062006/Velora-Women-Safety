package com.velora.sosservice.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "sos_requests", indexes = {
        @Index(name = "idx_sos_phone_status", columnList = "phone,status"),
        @Index(name = "idx_sos_officer", columnList = "assignedOfficerId")
})
public class SOSRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 32)
    private String phone;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(length = 500)
    private String notes = "Emergency SOS triggered";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private SosStatus status = SosStatus.NEW;

    @Column(nullable = false)
    private int notifiedContactsCount = 0;

    @Column(nullable = false, length = 48)
    private String dispatchMode = "DEV_MODE_RECORDED";

    @Column(length = 36)
    private String assignedOfficerId;

    @Column(length = 64)
    private String assignedOfficialPoliceId;

    @Column(length = 120)
    private String assignedOfficerName;

    @Column(length = 32)
    private String assignedOfficerPhone;

    @Column(nullable = false)
    private boolean authorizedForPolice = false;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    private Instant resolvedAt;

    public String getId() { return id; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public SosStatus getStatus() { return status; }
    public void setStatus(SosStatus status) { this.status = status; }
    public int getNotifiedContactsCount() { return notifiedContactsCount; }
    public void setNotifiedContactsCount(int notifiedContactsCount) { this.notifiedContactsCount = notifiedContactsCount; }
    public String getDispatchMode() { return dispatchMode; }
    public void setDispatchMode(String dispatchMode) { this.dispatchMode = dispatchMode; }
    public String getAssignedOfficerId() { return assignedOfficerId; }
    public void setAssignedOfficerId(String assignedOfficerId) { this.assignedOfficerId = assignedOfficerId; }
    public String getAssignedOfficialPoliceId() { return assignedOfficialPoliceId; }
    public void setAssignedOfficialPoliceId(String assignedOfficialPoliceId) { this.assignedOfficialPoliceId = assignedOfficialPoliceId; }
    public String getAssignedOfficerName() { return assignedOfficerName; }
    public void setAssignedOfficerName(String assignedOfficerName) { this.assignedOfficerName = assignedOfficerName; }
    public String getAssignedOfficerPhone() { return assignedOfficerPhone; }
    public void setAssignedOfficerPhone(String assignedOfficerPhone) { this.assignedOfficerPhone = assignedOfficerPhone; }
    public boolean isAuthorizedForPolice() { return authorizedForPolice; }
    public void setAuthorizedForPolice(boolean authorizedForPolice) { this.authorizedForPolice = authorizedForPolice; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
}
