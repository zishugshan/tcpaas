package com.imscpaas.sms.controller;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/mock-provider")
@Profile("dev")
public class MockSmsProviderController {

    @PostMapping("/send")
    public ResponseEntity<Map<String, String>> sendSms(@RequestBody Map<String, Object> body) {
        String messageId = "mock-" + UUID.randomUUID().toString().substring(0, 8);
        return ResponseEntity.ok(Map.of("messageId", messageId));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }
}
