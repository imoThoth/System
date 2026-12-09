package com.personalsystem.sync.web;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Is the server up? Needs no token. */
@RestController
class HealthController {
    @GetMapping("/v1/health")
    Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
