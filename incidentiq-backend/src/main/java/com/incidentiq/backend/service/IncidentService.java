package com.incidentiq.backend.service;

import com.incidentiq.backend.entity.Incident;
import com.incidentiq.backend.exception.IncidentNotFoundException;
import com.incidentiq.backend.repository.IncidentRepository;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;



@Service
public class IncidentService {

    private final IncidentRepository incidentRepository;

    public IncidentService(IncidentRepository incidentRepository) {
        this.incidentRepository = incidentRepository;
    }

    

    public Page<Incident> getAllIncidents(int page, int size, String sortBy, String direction) {

    Sort sort = direction.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();

    Pageable pageable = PageRequest.of(page, size, sort);

    return incidentRepository.findAll(pageable);
}

public Page<Incident> getIncidentsBySeverity(
        String severity, int page, int size, String sortBy, String direction) {

    Sort sort = direction.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();

    Pageable pageable = PageRequest.of(page, size, sort);

    return incidentRepository.findAllBySeverity(severity, pageable);
}
public Page<Incident> searchIncidents(
        String keyword, int page, int size, String sortBy, String direction) {

    Sort sort = direction.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();

    Pageable pageable = PageRequest.of(page, size, sort);

    return incidentRepository
            .findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                    keyword, keyword, pageable);
}
public Page<Incident> getIncidentsByStatus(
        String status, int page, int size, String sortBy, String direction) {

    Sort sort = direction.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();

    Pageable pageable = PageRequest.of(page, size, sort);

    return incidentRepository.findAllByStatusIgnoreCase(status, pageable);
}
public Incident getIncidentById(Long id) {

    return incidentRepository.findById(id)
            .orElseThrow(() -> new IncidentNotFoundException(
                    "Incident not found with id: " + id));
}

public Incident updateIncident(Long id, Incident updatedIncident) {

    Incident existingIncident = incidentRepository.findById(id)
            .orElseThrow(() -> new IncidentNotFoundException(
                    "Incident not found with id: " + id));

    existingIncident.setTitle(updatedIncident.getTitle());
    existingIncident.setDescription(updatedIncident.getDescription());
    existingIncident.setSeverity(updatedIncident.getSeverity());
    existingIncident.setStatus(updatedIncident.getStatus());
    existingIncident.setAffectedService(updatedIncident.getAffectedService());

    return incidentRepository.save(existingIncident);
}

    public Incident createIncident(Incident incident) {
        return incidentRepository.save(incident);
    }

    public void deleteIncident(Long id) {

    Incident existingIncident = incidentRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Incident not found with id: " + id));

    incidentRepository.delete(existingIncident);
}

}