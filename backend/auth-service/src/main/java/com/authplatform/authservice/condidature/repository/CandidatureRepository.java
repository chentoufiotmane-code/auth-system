package com.authplatform.authservice.condidature.repository;


import com.authplatform.authservice.condidature.entity.Candidature;
import com.authplatform.authservice.condidature.entity.FormationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidatureRepository
        extends JpaRepository<Candidature, Long> {

    boolean existsByStudentProfileIdAndAcademicYearAndFormationType(
            Long studentProfileId,
            String academicYear,
            FormationType formationType
    );

    Optional<Candidature> findByStudentProfileIdAndAcademicYearAndFormationType(
            Long studentProfileId,
            String academicYear,
            FormationType formationType
    );

    List<Candidature> findAllByFormationTypeOrderByCreatedAtDesc(FormationType formationType);

    /**
     * Global admin listing: every candidature, regardless of the instance
     * (formation type) it was submitted on.
     */
    List<Candidature> findAllByOrderByCreatedAtDesc();
}
