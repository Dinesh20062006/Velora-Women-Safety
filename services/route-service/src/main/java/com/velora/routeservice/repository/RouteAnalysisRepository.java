package com.velora.routeservice.repository;

import com.velora.routeservice.entity.RouteAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RouteAnalysisRepository extends JpaRepository<RouteAnalysis, String> {
    List<RouteAnalysis> findTop30ByOrderByCreatedAtDesc();
    List<RouteAnalysis> findTop30ByUserPhoneOrderByCreatedAtDesc(String userPhone);
}
