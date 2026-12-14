package com.dangtiendat.eshop.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    @GetMapping("/api/health")
    public Status health() {
        return new Status("eshop-ai", "UP");
    }

    public record Status(String application, String status) { }
}
