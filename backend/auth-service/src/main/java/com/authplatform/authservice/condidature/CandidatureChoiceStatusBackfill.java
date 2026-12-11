package com.authplatform.authservice.condidature;

import com.authplatform.authservice.condidature.repository.CandidatureChoixRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * One-time data migration for candidatures created before decisions were
 * tracked per filière choice.
 *
 * <p>Copies the historical formation status onto each choice when the choice
 * status is still null. Idempotent: rows already carrying a status are left
 * untouched, so it is safe to run on every startup.</p>
 */
@Component
public class CandidatureChoiceStatusBackfill implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(CandidatureChoiceStatusBackfill.class);

    private final CandidatureChoixRepository candidatureChoixRepository;

    public CandidatureChoiceStatusBackfill(
            CandidatureChoixRepository candidatureChoixRepository) {
        this.candidatureChoixRepository = candidatureChoixRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int updated = candidatureChoixRepository.backfillLegacyStatuses();

        if (updated > 0) {
            log.info("Backfilled the status of {} legacy candidature choice(s).",
                    updated);
        }
    }
}
