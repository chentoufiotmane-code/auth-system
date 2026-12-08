package com.authplatform.authservice.config;

import com.authplatform.authservice.condidature.entity.FormationType;

public record InstanceConfigResponse(
        FormationType formationType,
        String label,
        String academicYear
) {
}
