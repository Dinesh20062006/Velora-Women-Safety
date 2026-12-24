package com.velora.routeservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;

public class CandidateRouteDto {
    private String name = "Candidate Route";
    private String distanceText = "Unavailable";
    private String durationText = "Unavailable";
    private List<double[]> path = List.of();
    private Double startLat;
    private Double startLng;
    private Double endLat;
    private Double endLng;

    @Min(0) @Max(1)
    private Double lighting;

    @Min(0) @Max(1)
    private Double cctv;

    @Min(0) @Max(1)
    private Double crowd;

    @Min(0) @Max(1)
    private Double policeProximity;

    @Min(0) @Max(1)
    private Double emergencyProximity;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDistanceText() { return distanceText; }
    public void setDistanceText(String distanceText) { this.distanceText = distanceText; }
    public String getDurationText() { return durationText; }
    public void setDurationText(String durationText) { this.durationText = durationText; }
    public List<double[]> getPath() { return path; }
    public void setPath(List<double[]> path) { this.path = path; }
    public Double getStartLat() { return startLat; }
    public void setStartLat(Double startLat) { this.startLat = startLat; }
    public Double getStartLng() { return startLng; }
    public void setStartLng(Double startLng) { this.startLng = startLng; }
    public Double getEndLat() { return endLat; }
    public void setEndLat(Double endLat) { this.endLat = endLat; }
    public Double getEndLng() { return endLng; }
    public void setEndLng(Double endLng) { this.endLng = endLng; }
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
}
