package com.velora.incidentservice.dto;

import jakarta.validation.constraints.NotBlank;

public class PoliceInvestigationRequest {
    private String status;

    @NotBlank(message = "Action description or notes are required")
    private String actionDescription;

    private String notes = "";

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getActionDescription() { return actionDescription; }
    public void setActionDescription(String actionDescription) { this.actionDescription = actionDescription; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
