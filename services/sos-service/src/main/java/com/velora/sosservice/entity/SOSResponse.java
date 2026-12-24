package com.velora.sosservice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "sos_responses", indexes = {
        @Index(name = "idx_sos_resp_sos", columnList = "sos_id"),
        @Index(name = "idx_sos_resp_officer", columnList = "policeOfficerId")
})
public class SOSResponse {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sos_id", nullable = false)
    private SOSRequest sos;

    @Column(nullable = false, length = 36)
    private String policeOfficerId;

    @Column(nullable = false, length = 64)
    private String officialPoliceId;

    @Column(nullable = false, length = 32)
    private String responseStatus;

    @Column(length = 1000)
    private String responseNotes = "";

    @Column(nullable = false)
    private Instant acknowledgedAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public SOSRequest getSos() { return sos; }
    public void setSos(SOSRequest sos) { this.sos = sos; }
    public String getPoliceOfficerId() { return policeOfficerId; }
    public void setPoliceOfficerId(String policeOfficerId) { this.policeOfficerId = policeOfficerId; }
    public String getOfficialPoliceId() { return officialPoliceId; }
    public void setOfficialPoliceId(String officialPoliceId) { this.officialPoliceId = officialPoliceId; }
    public String getResponseStatus() { return responseStatus; }
    public void setResponseStatus(String responseStatus) { this.responseStatus = responseStatus; }
    public String getResponseNotes() { return responseNotes; }
    public void setResponseNotes(String responseNotes) { this.responseNotes = responseNotes; }
    public Instant getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(Instant acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
