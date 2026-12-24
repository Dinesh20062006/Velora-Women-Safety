package com.velora.userservice.dto;

import jakarta.validation.constraints.NotBlank;

public class CreatePoliceRequest {
    @NotBlank(message = "Official Police ID is required")
    private String officialPoliceId;

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Email is required")
    private String email;

    @NotBlank(message = "Contact number is required")
    private String contactNumber;

    @NotBlank(message = "Password is required")
    private String password;

    private String designation = "Inspector";
    private String policeStation = "Central Women Safety Cell";
    private String district = "Namakkal";
    private boolean approved = false;

    public String getOfficialPoliceId() { return officialPoliceId; }
    public void setOfficialPoliceId(String officialPoliceId) { this.officialPoliceId = officialPoliceId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
    public String getPoliceStation() { return policeStation; }
    public void setPoliceStation(String policeStation) { this.policeStation = policeStation; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
}
