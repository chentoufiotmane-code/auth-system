package com.authplatform.authservice.condidature.repository;


import com.authplatform.authservice.condidature.entity.Candidature;
import com.authplatform.authservice.condidature.entity.FormationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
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

    /**
     * Candidatures containing at least one choice in the given filières.
     * Used by professors, whose scope is defined by their assigned filières.
     */
    @Query("""
            select distinct c
            from Candidature c
            join c.formations f
            join f.choix ch
            where ch.filiere.id in :filiereIds
            order by c.createdAt desc
            """)
    List<Candidature> findAllByFiliereIds(
            @Param("filiereIds") Collection<Long> filiereIds
    );

    /**
     * Whether a student has at least one candidature involving one of the
     * given filières. Used to authorize access to the candidate's PDF.
     */
    @Query("""
            select count(distinct c)
            from Candidature c
            join c.formations f
            join f.choix ch
            where c.studentProfile.id = :studentProfileId
              and ch.filiere.id in :filiereIds
            """)
    long countByStudentProfileIdAndFiliereIds(
            @Param("studentProfileId") Long studentProfileId,
            @Param("filiereIds") Collection<Long> filiereIds
    );

    /**
     * Candidatures containing a choice for one specific filière. Used to build
     * the downloadable candidate list of that filière.
     */
    @Query("""
            select distinct c
            from Candidature c
            join c.formations f
            join f.choix ch
            where ch.filiere.id = :filiereId
            order by c.createdAt desc
            """)
    List<Candidature> findAllByFiliereId(@Param("filiereId") Long filiereId);
}
