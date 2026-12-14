package com.instakill.api.rest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    @Value("${INSTANCE_NAME:unknown}")
    private String instanceName;

    @GetMapping
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "instance", instanceName
        );
    }
}