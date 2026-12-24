package com.velora.userservice.dto;

import jakarta.validation.constraints.NotBlank;

public class ContactRequest {
    @NotBlank(message = "Contact name is required")
    private String name;

    @NotBlank(message = "Contact phone is required")
    private String phone;

    private String relationship = "Family";

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getRelationship() { return relationship; }
    public void setRelationship(String relationship) { this.relationship = relationship; }
}
