package com.authplatform.authservice.config;

import com.authplatform.authservice.condidature.entity.FormationType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Describes the formation mode this deployment is configured for.
 *
 * <p>Every instance runs the same codebase, but exposes exactly one
 * formation type (INITIALE or TEMPS_AMENAGE). The type is provided through
 * the {@code APP_FORMATION_TYPE} environment variable and is used to scope
 * filières, candidatures and admin views.</p>
 */
@Component
public class InstanceConfig {

    private final FormationType formationType;
    private final String label;
    private final String academicYear;

    public InstanceConfig(
            @Value("${app.formation-type:INITIALE}") String formationType,
            @Value("${app.formation-label:}") String label,
            @Value("${app.academic-year:2025-2026}") String academicYear) {

        this.formationType = parseFormationType(formationType);
        this.label = resolveLabel(label, this.formationType);
        this.academicYear = requireText(academicYear, "app.academic-year");
    }

    public FormationType formationType() {
        return formationType;
    }

    public String label() {
        return label;
    }

    public String academicYear() {
        return academicYear;
    }

    private static FormationType parseFormationType(String value) {
        String normalized = requireText(value, "APP_FORMATION_TYPE")
                .trim()
                .toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');

        try {
            return FormationType.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "Invalid APP_FORMATION_TYPE '" + value + "'. Expected INITIALE or TEMPS_AMENAGE.",
                    exception
            );
        }
    }

    private static String resolveLabel(String label, FormationType formationType) {
        if (label == null || label.isBlank()) {
            return formationType.label();
        }
        return label.trim();
    }

    private static String requireText(String value, String property) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Property '" + property + "' must not be blank.");
        }
        return value.trim();
    }
}
