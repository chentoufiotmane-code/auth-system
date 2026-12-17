package com.authplatform.authservice.condidature;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Adds the legal notice acceptance columns and backfills candidatures created
 * before the checkbox existed. Those candidatures are considered accepted so
 * they stay valid and their receipt remains available.
 */
@Component
public class CandidatureLegalNoticeMigration implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(CandidatureLegalNoticeMigration.class);

    private final JdbcTemplate jdbcTemplate;

    public CandidatureLegalNoticeMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute(
                "ALTER TABLE candidatures "
                        + "ADD COLUMN IF NOT EXISTS legal_notice_accepted "
                        + "BOOLEAN NOT NULL DEFAULT false");
        jdbcTemplate.execute(
                "ALTER TABLE candidatures "
                        + "ADD COLUMN IF NOT EXISTS legal_notice_accepted_at TIMESTAMP");

        int backfilled = jdbcTemplate.update(
                """
                UPDATE candidatures
                SET legal_notice_accepted = true,
                    legal_notice_accepted_at = COALESCE(confirmed_at, created_at)
                WHERE legal_notice_accepted = false
                  AND legal_notice_accepted_at IS NULL
                """);

        if (backfilled > 0) {
            log.info("Backfilled legal notice acceptance for {} candidature(s).", backfilled);
        }
    }
}
