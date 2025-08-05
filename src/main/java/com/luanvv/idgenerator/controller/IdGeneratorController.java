package com.luanvv.idgenerator.controller;

import com.luanvv.idgenerator.service.IdGeneratorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/v1/ids")
public class IdGeneratorController {
    
    @Autowired
    private IdGeneratorService idGeneratorService;
    
    @Value("${server.port:8080}")
    private String serverPort;
    
    @Value("${spring.application.name:id-generator}")
    private String applicationName;
    
    @GetMapping("/uuid")
    public Map<String, Object> generateUUID() {
        Map<String, Object> response = new HashMap<>();
        response.put("id", idGeneratorService.generateUUID());
        response.put("type", "UUID");
        response.put("timestamp", System.currentTimeMillis());
        response.put("server_port", serverPort);
        response.put("application", applicationName);
        return response;
    }
    
    @GetMapping("/sequential")
    public Map<String, Object> generateSequentialId() {
        Map<String, Object> response = new HashMap<>();
        response.put("id", idGeneratorService.generateSequentialId());
        response.put("type", "SEQUENTIAL");
        response.put("timestamp", System.currentTimeMillis());
        response.put("server_port", serverPort);
        response.put("application", applicationName);
        return response;
    }
    
    @GetMapping("/concatenation")
    public Map<String, Object> generateConcatenation() {
        Map<String, Object> response = new HashMap<>();
        response.put("id", idGeneratorService.generateConcatenation());
        response.put("serverId", idGeneratorService.getPodId());
        response.put("type", "CONCATENATION");
        response.put("timestamp", System.currentTimeMillis());
        response.put("application", applicationName);
        return response;
    }
    
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "ID Generator Service");
        response.put("server_port", serverPort);
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }
}
