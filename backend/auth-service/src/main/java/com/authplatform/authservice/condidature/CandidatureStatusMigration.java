package com.authplatform.authservice.condidature;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * The pending candidature status used to be {@code SUBMITTED}. It has been
 * removed: a candidature waiting for a decision is now {@code UNDER_REVIEW}
 * from the moment it is created.
 *
 * <p>Older databases may still contain {@code SUBMITTED} values (or nulls,
 * which were also treated as submitted). This idempotent migration rewrites
 * them so the entities stay readable after the enum change.</p>
 */
@Component
public class CandidatureStatusMigration implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(CandidatureStatusMigration.class);

    private final JdbcTemplate jdbcTemplate;

    public CandidatureStatusMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        int formations = jdbcTemplate.update(
                "UPDATE formation_candidatures SET status = 'UNDER_REVIEW' "
                        + "WHERE status = 'SUBMITTED'");

        int choix = jdbcTemplate.update(
                "UPDATE candidature_choix SET status = 'UNDER_REVIEW' "
                        + "WHERE status IS NULL OR status = 'SUBMITTED'");

        if (formations + choix > 0) {
            log.info(
                    "Migrated {} legacy pending candidature row(s) from SUBMITTED to UNDER_REVIEW",
                    formations + choix
            );
        }
    }
}
