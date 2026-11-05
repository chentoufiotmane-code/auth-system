package com.authplatform.authservice.condidature.repository;


import com.authplatform.authservice.condidature.entity.Candidature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CandidatureRepository
        extends JpaRepository<Candidature, Long> {

    boolean existsByStudentProfileIdAndAcademicYear(
            Long studentProfileId,
            String academicYear
    );

    Optional<Candidature> findByStudentProfileIdAndAcademicYear(
            Long studentProfileId,
            String academicYear
    );

    java.util.List<Candidature> findAllByOrderByCreatedAtDesc();
}