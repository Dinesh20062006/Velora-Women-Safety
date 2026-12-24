package com.velora.routeservice.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "route_analyses", indexes = @Index(name = "idx_route_user", columnList = "userPhone"))
public class RouteAnalysis {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(length = 32)
    private String userPhone = "";

    @Column(nullable = false, length = 255)
    private String source;

    @Column(nullable = false, length = 255)
    private String destination;

    @Column(nullable = false, length = 255)
    private String routeName;

    @Column(length = 64)
    private String distanceText = "Unavailable";

    @Column(length = 64)
    private String durationText = "Unavailable";

    private Double lighting;
    private Double cctv;
    private Double crowd;
    private Double policeProximity;
    private Double emergencyProximity;

    @Column(nullable = false)
    private double riskScore;

    @Column(nullable = false, length = 24)
    private String riskCategory;

    @Column(nullable = false)
    private boolean recommended = false;

    @Column(nullable = false)
    private boolean mlConnected = true;

    @Column(length = 1000)
    private String explanation;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public String getUserPhone() { return userPhone; }
    public void setUserPhone(String userPhone) { this.userPhone = userPhone; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public String getRouteName() { return routeName; }
    public void setRouteName(String routeName) { this.routeName = routeName; }
    public String getDistanceText() { return distanceText; }
    public void setDistanceText(String distanceText) { this.distanceText = distanceText; }
    public String getDurationText() { return durationText; }
    public void setDurationText(String durationText) { this.durationText = durationText; }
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
    public double getRiskScore() { return riskScore; }
    public void setRiskScore(double riskScore) { this.riskScore = riskScore; }
    public String getRiskCategory() { return riskCategory; }
    public void setRiskCategory(String riskCategory) { this.riskCategory = riskCategory; }
    public boolean isRecommended() { return recommended; }
    public void setRecommended(boolean recommended) { this.recommended = recommended; }
    public boolean isMlConnected() { return mlConnected; }
    public void setMlConnected(boolean mlConnected) { this.mlConnected = mlConnected; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
