package com.incidentiq.backend.controller;

import com.incidentiq.backend.entity.IncidentUpdate;
import com.incidentiq.backend.repository.IncidentRepository;
import com.incidentiq.backend.repository.IncidentUpdateRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/incidents/{incidentId}/updates")
@CrossOrigin(origins = "http://localhost:5173")
public class IncidentUpdateController {

    private final IncidentRepository incidentRepository;
    private final IncidentUpdateRepository updateRepository;

    public IncidentUpdateController(
            IncidentRepository incidentRepository,
            IncidentUpdateRepository updateRepository) {
        this.incidentRepository = incidentRepository;
        this.updateRepository = updateRepository;
    }

    @GetMapping
    public List<IncidentUpdate> getUpdates(
            @PathVariable Long incidentId) {
        ensureIncidentExists(incidentId);

        return updateRepository
                .findAllByIncidentIdOrderByCreatedAtDesc(incidentId);
    }

    @PostMapping
    public ResponseEntity<IncidentUpdate> addUpdate(
            @PathVariable Long incidentId,
            @Valid @RequestBody UpdateRequest request) {
        ensureIncidentExists(incidentId);

        IncidentUpdate update = new IncidentUpdate(
                incidentId,
                request.message().trim());

        IncidentUpdate savedUpdate = updateRepository.save(update);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(savedUpdate);
    }

    private void ensureIncidentExists(Long incidentId) {
        if (!incidentRepository.existsById(incidentId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Incident not found with id: " + incidentId);
        }
    }

    public record UpdateRequest(
            @NotBlank(message = "Update message is required")
            String message) {
    }
}