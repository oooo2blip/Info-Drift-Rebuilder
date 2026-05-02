package com.drifter.controller;

import com.drifter.entity.Fragment;
import com.drifter.service.FragmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/fragments")
@RequiredArgsConstructor
public class FragmentController {
    
    private final FragmentService fragmentService;
    
    @GetMapping
    public List<Fragment> getAllFragments() {
        return fragmentService.getAllFragments();
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Fragment> getFragmentById(@PathVariable Long id) {
        return fragmentService.getFragmentById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    
    @PostMapping
    public Fragment createFragment(@RequestBody Map<String, Object> request) {
        String content = (String) request.get("content");
        String tags = (String) request.get("tags");
        Double weight = request.get("weight") != null ? 
                ((Number) request.get("weight")).doubleValue() : 1.0;
        Fragment.Faction faction = parseFaction((String) request.get("faction"));
        return fragmentService.createFragment(content, tags, weight, faction);
    }
    
    private Fragment.Faction parseFaction(String factionStr) {
        if (factionStr == null) {
            return Fragment.Faction.NEUTRAL;
        }
        try {
            return Fragment.Faction.valueOf(factionStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return Fragment.Faction.NEUTRAL;
        }
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFragment(@PathVariable Long id) {
        if (fragmentService.deleteFragment(id)) {
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }
    
    @PostMapping("/{id}/increase-weight")
    public ResponseEntity<Fragment> increaseWeight(@PathVariable Long id) {
        Fragment fragment = fragmentService.increaseWeight(id);
        return fragment != null ? ResponseEntity.ok(fragment) : ResponseEntity.notFound().build();
    }
    
    @PostMapping("/{id}/decrease-weight")
    public ResponseEntity<Fragment> decreaseWeight(@PathVariable Long id) {
        Fragment fragment = fragmentService.decreaseWeight(id);
        return fragment != null ? ResponseEntity.ok(fragment) : ResponseEntity.notFound().build();
    }
    
    @PostMapping("/{id}/disable")
    public ResponseEntity<Fragment> disableFragment(@PathVariable Long id) {
        Fragment fragment = fragmentService.setDisabled(id, true);
        return fragment != null ? ResponseEntity.ok(fragment) : ResponseEntity.notFound().build();
    }
    
    @PostMapping("/{id}/enable")
    public ResponseEntity<Fragment> enableFragment(@PathVariable Long id) {
        Fragment fragment = fragmentService.setDisabled(id, false);
        return fragment != null ? ResponseEntity.ok(fragment) : ResponseEntity.notFound().build();
    }
}
