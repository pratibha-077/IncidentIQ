package com.incidentiq.backend.controller;

import com.incidentiq.backend.service.RcaService;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/incidents")
@CrossOrigin(origins = "http://localhost:5173")
public class RcaController {

    private final RcaService rcaService;

    public RcaController(RcaService rcaService) {
        this.rcaService = rcaService;
    }

    @PostMapping("/{id}/rca")
    public ResponseEntity<Map<String, Object>> analyzeIncident(
            @PathVariable Long id) {

        String analysis = rcaService.analyzeIncident(id);

        return ResponseEntity.ok(Map.of(
                "incidentId", id,
                "analysis", analysis));
    }
}