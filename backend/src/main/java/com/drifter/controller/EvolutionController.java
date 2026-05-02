package com.drifter.controller;

import com.drifter.entity.EvolutionLog;
import com.drifter.entity.EvolutionRelation;
import com.drifter.repository.EvolutionLogRepository;
import com.drifter.repository.EvolutionRelationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class EvolutionController {
    
    private final EvolutionLogRepository logRepository;
    private final EvolutionRelationRepository relationRepository;
    
    @GetMapping("/logs")
    public List<EvolutionLog> getAllLogs() {
        return logRepository.findAllByOrderByCreatedAtDesc();
    }
    
    @GetMapping("/logs/recent")
    public List<EvolutionLog> getRecentLogs(@RequestParam(defaultValue = "20") int limit) {
        return logRepository.findTop20ByOrderByCreatedAtDesc();
    }
    
    @GetMapping("/relations/child/{childId}")
    public ResponseEntity<List<EvolutionRelation>> getRelationsByChildId(@PathVariable Long childId) {
        List<EvolutionRelation> relations = relationRepository.findByChildId(childId);
        return ResponseEntity.ok(relations);
    }
    
    @GetMapping("/relations/parent/{parentId}")
    public ResponseEntity<List<EvolutionRelation>> getRelationsByParentId(@PathVariable Long parentId) {
        List<EvolutionRelation> relations = relationRepository.findByParentAIdOrParentBId(parentId, parentId);
        return ResponseEntity.ok(relations);
    }
}
