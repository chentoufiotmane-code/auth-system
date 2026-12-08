package com.authplatform.authservice.config;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class InstanceConfigController {

    private final InstanceConfig instanceConfig;

    public InstanceConfigController(InstanceConfig instanceConfig) {
        this.instanceConfig = instanceConfig;
    }

    @GetMapping("/config")
    public InstanceConfigResponse config() {
        return new InstanceConfigResponse(
                instanceConfig.formationType(),
                instanceConfig.label(),
                instanceConfig.academicYear()
        );
    }
}
