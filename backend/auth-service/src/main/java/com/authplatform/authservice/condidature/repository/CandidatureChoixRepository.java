package com.authplatform.authservice.condidature.repository;

import com.authplatform.authservice.condidature.entity.CandidatureChoix;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CandidatureChoixRepository
        extends JpaRepository<CandidatureChoix, Long> {

    /**
     * One-time backfill for rows created before per-choice decisions existed:
     * copy the historical formation status to each choice.
     */
    @Modifying
    @Query(value = """
            update candidature_choix ch
            set status = fc.status
            from formation_candidatures fc
            where ch.formation_candidature_id = fc.id
              and ch.status is null
            """, nativeQuery = true)
    int backfillLegacyStatuses();
}
