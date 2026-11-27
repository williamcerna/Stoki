package com.stoki.backend.controller;

import com.stoki.backend.dto.DashboardResponse;
import com.stoki.backend.service.DashboardService;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "*")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public DashboardResponse obtenerDashboard() {
        return dashboardService.obtenerResumen();
    }
}