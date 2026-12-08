package com.incidentiq.backend.repository;

import com.incidentiq.backend.entity.IncidentUpdate;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidentUpdateRepository
        extends JpaRepository<IncidentUpdate, Long> {

    List<IncidentUpdate> findAllByIncidentIdOrderByCreatedAtDesc(
            Long incidentId);
}