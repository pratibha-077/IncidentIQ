package com.incidentiq.backend.controller;

import com.incidentiq.backend.entity.Incident;
import com.incidentiq.backend.service.IncidentService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;

import jakarta.validation.Valid;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @PostMapping
    public ResponseEntity<Incident> createIncident(
            @Valid @RequestBody Incident incident) {

    Incident createdIncident = incidentService.createIncident(incident);

    return ResponseEntity.status(HttpStatus.CREATED).body(createdIncident);
}

    @GetMapping
public Page<Incident> getAllIncidents(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "5") int size,
        @RequestParam(defaultValue = "id") String sortBy,
        @RequestParam(defaultValue = "desc") String direction) {

    return incidentService.getAllIncidents(page, size, sortBy, direction);
}
@GetMapping("/severity/{severity}")
public Page<Incident> getIncidentsBySeverity(
        @PathVariable String severity,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "5") int size,
        @RequestParam(defaultValue = "id") String sortBy,
        @RequestParam(defaultValue = "desc") String direction) {

    return incidentService.getIncidentsBySeverity(
            severity, page, size, sortBy, direction);
}
@GetMapping("/search")
public Page<Incident> searchIncidents(
        @RequestParam String keyword,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "5") int size,
        @RequestParam(defaultValue = "id") String sortBy,
        @RequestParam(defaultValue = "desc") String direction) {

    return incidentService.searchIncidents(
            keyword, page, size, sortBy, direction);
}

@GetMapping("/status/{status}")
public Page<Incident> getIncidentsByStatus(
        @PathVariable String status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "5") int size,
        @RequestParam(defaultValue = "id") String sortBy,
        @RequestParam(defaultValue = "desc") String direction) {

    return incidentService.getIncidentsByStatus(
            status, page, size, sortBy, direction);
}
    @GetMapping("/{id}")
public Incident getIncidentById(@PathVariable Long id) {
    return incidentService.getIncidentById(id);
}

   @PutMapping("/{id}")
public Incident updateIncident(
        @PathVariable Long id,
        @Valid @RequestBody Incident incident) {
    return incidentService.updateIncident(id, incident);
}

@DeleteMapping("/{id}")
public ResponseEntity<Void> deleteIncident(@PathVariable Long id) {

    incidentService.deleteIncident(id);

    return ResponseEntity.noContent().build();
}

}