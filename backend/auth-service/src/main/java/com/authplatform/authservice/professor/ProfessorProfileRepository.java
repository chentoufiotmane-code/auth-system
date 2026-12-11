package com.authplatform.authservice.professor;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProfessorProfileRepository
        extends JpaRepository<ProfessorProfile, Long> {

    @EntityGraph(attributePaths = "filieres")
    Optional<ProfessorProfile> findByKeycloakId(String keycloakId);

    boolean existsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "filieres")
    List<ProfessorProfile> findAllByOrderByLastNameAscFirstNameAsc();
}
