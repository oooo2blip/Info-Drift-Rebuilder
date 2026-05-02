package com.drifter.controller;

import com.drifter.service.DriftRecombinationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/drift")
@RequiredArgsConstructor
public class DriftController {
    
    private final DriftRecombinationService driftService;
    
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("isRunning", driftService.isRunning());
        return ResponseEntity.ok(status);
    }
    
    @PostMapping("/start")
    public ResponseEntity<Map<String, Object>> start() {
        driftService.setRunning(true);
        Map<String, Object> result = new HashMap<>();
        result.put("isRunning", true);
        result.put("message", "漂移重组已开始");
        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/pause")
    public ResponseEntity<Map<String, Object>> pause() {
        driftService.setRunning(false);
        Map<String, Object> result = new HashMap<>();
        result.put("isRunning", false);
        result.put("message", "漂移重组已暂停");
        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/trigger")
    public ResponseEntity<Map<String, Object>> triggerOnce() {
        DriftRecombinationService.RecombinationResult result = driftService.recombine();
        
        Map<String, Object> response = new HashMap<>();
        if (result != null) {
            response.put("success", true);
            response.put("fragmentA", result.getFragmentA());
            response.put("fragmentB", result.getFragmentB());
            response.put("newFragment", result.getNewFragment());
            response.put("combinationType", result.getCombinationType());
        } else {
            response.put("success", false);
            response.put("message", "碎片数量不足，无法进行重组");
        }
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/recent")
    public ResponseEntity<List<DriftRecombinationService.RecombinationResult>> getRecentResults() {
        return ResponseEntity.ok(driftService.getRecentResults());
    }
}
