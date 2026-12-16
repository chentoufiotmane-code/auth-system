package com.authplatform.authservice.condidature;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Decisions are now handled outside the platform. The columns that used to
 * store the accept/refuse workflow are no longer mapped by JPA; this migration
 * removes them from existing databases so the "status" column (which was
 * NOT NULL) cannot block new candidatures.
 */
@Component
public class CandidatureLegacyColumnsMigration implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(CandidatureLegacyColumnsMigration.class);

    private final JdbcTemplate jdbcTemplate;

    public CandidatureLegacyColumnsMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute(
                "ALTER TABLE formation_candidatures DROP COLUMN IF EXISTS status");

        dropForeignKeysOn("candidature_choix", "decided_by_professor_id");
        jdbcTemplate.execute(
                "ALTER TABLE candidature_choix DROP COLUMN IF EXISTS status");
        jdbcTemplate.execute(
                "ALTER TABLE candidature_choix DROP COLUMN IF EXISTS decided_at");
        jdbcTemplate.execute(
                "ALTER TABLE candidature_choix DROP COLUMN IF EXISTS decided_by_professor_id");
        jdbcTemplate.execute(
                "ALTER TABLE candidature_choix DROP COLUMN IF EXISTS rejection_reason");

        log.info("Removed legacy candidature decision columns (if present).");
    }

    /**
     * PostgreSQL refuses to drop a column that is still referenced by a
     * foreign key, so the generated constraints are removed first.
     */
    private void dropForeignKeysOn(String table, String column) {
        List<String> constraints = jdbcTemplate.queryForList(
                """
                SELECT con.conname
                FROM pg_constraint con
                JOIN pg_class rel ON rel.oid = con.conrelid
                JOIN pg_namespace ns ON ns.oid = rel.relnamespace
                JOIN pg_attribute att ON att.attrelid = rel.oid
                WHERE ns.nspname = current_schema()
                  AND rel.relname = ?
                  AND con.contype = 'f'
                  AND att.attname = ?
                  AND att.attnum = ANY(con.conkey)
                """,
                String.class,
                table,
                column
        );

        for (String constraint : constraints) {
            String quoted = "\"" + constraint.replace("\"", "\"\"") + "\"";
            jdbcTemplate.execute(
                    "ALTER TABLE " + table + " DROP CONSTRAINT IF EXISTS " + quoted);
        }
    }
}
