package com.velora.routeservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.List;

public class AnalyzeRoutesRequest {
    @NotBlank(message = "Source location is required")
    private String source;

    @NotBlank(message = "Destination location is required")
    private String destination;

    private String userPhone = "";

    private Double lighting;
    private Double cctv;
    private Double crowd;
    private Double policeProximity;
    private Double emergencyProximity;

    @Valid
    private List<CandidateRouteDto> routes = new ArrayList<>();

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public String getUserPhone() { return userPhone; }
    public void setUserPhone(String userPhone) { this.userPhone = userPhone; }
    public Double getLighting() { return lighting; }
    public void setLighting(Double lighting) { this.lighting = lighting; }
    public Double getCctv() { return cctv; }
    public void setCctv(Double cctv) { this.cctv = cctv; }
    public Double getCrowd() { return crowd; }
    public void setCrowd(Double crowd) { this.crowd = crowd; }
    public Double getPoliceProximity() { return policeProximity; }
    public void setPoliceProximity(Double policeProximity) { this.policeProximity = policeProximity; }
    public Double getEmergencyProximity() { return emergencyProximity; }
    public void setEmergencyProximity(Double emergencyProximity) { this.emergencyProximity = emergencyProximity; }
    public List<CandidateRouteDto> getRoutes() { return routes; }
    public void setRoutes(List<CandidateRouteDto> routes) { this.routes = routes; }
}
