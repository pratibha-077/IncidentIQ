package com.incidentiq.backend.repository;

import com.incidentiq.backend.entity.Incident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
Page<Incident> findAllBySeverity(String severity, Pageable pageable);

Page<Incident> findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
        String title, String description, Pageable pageable);
        Page<Incident> findAllByStatusIgnoreCase(String status, Pageable pageable);
}