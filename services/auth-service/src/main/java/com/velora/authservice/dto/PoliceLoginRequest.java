package com.velora.authservice.dto;

import jakarta.validation.constraints.NotBlank;

public class PoliceLoginRequest {
    @NotBlank(message = "Official Police ID is required")
    private String officialPoliceId;

    @NotBlank(message = "Registered email or mobile number is required")
    private String identifier;

    @NotBlank(message = "Password is required")
    private String password;

    public String getOfficialPoliceId() { return officialPoliceId; }
    public void setOfficialPoliceId(String officialPoliceId) { this.officialPoliceId = officialPoliceId; }
    public String getIdentifier() { return identifier; }
    public void setIdentifier(String identifier) { this.identifier = identifier; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
