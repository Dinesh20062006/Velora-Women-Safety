package com.velora.incidentservice.dto;

import jakarta.validation.constraints.NotBlank;

public class AssignIncidentRequest {
    @NotBlank(message = "Police officer ID is required")
    private String policeOfficerId;

    @NotBlank(message = "Official Police ID is required")
    private String officialPoliceId;

    @NotBlank(message = "Officer name is required")
    private String officerName;

    private String officerPhone = "";
    private String assignedBy = "ADMIN";

    public String getPoliceOfficerId() { return policeOfficerId; }
    public void setPoliceOfficerId(String policeOfficerId) { this.policeOfficerId = policeOfficerId; }
    public String getOfficialPoliceId() { return officialPoliceId; }
    public void setOfficialPoliceId(String officialPoliceId) { this.officialPoliceId = officialPoliceId; }
    public String getOfficerName() { return officerName; }
    public void setOfficerName(String officerName) { this.officerName = officerName; }
    public String getOfficerPhone() { return officerPhone; }
    public void setOfficerPhone(String officerPhone) { this.officerPhone = officerPhone; }
    public String getAssignedBy() { return assignedBy; }
    public void setAssignedBy(String assignedBy) { this.assignedBy = assignedBy; }
}
