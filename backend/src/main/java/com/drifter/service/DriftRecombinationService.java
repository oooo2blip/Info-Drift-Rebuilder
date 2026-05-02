package com.drifter.service;

import com.drifter.entity.EvolutionLog;
import com.drifter.entity.EvolutionRelation;
import com.drifter.entity.Fragment;
import com.drifter.repository.EvolutionLogRepository;
import com.drifter.repository.EvolutionRelationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
@RequiredArgsConstructor
public class DriftRecombinationService {
    
    private final FragmentService fragmentService;
    private final EvolutionRelationRepository relationRepository;
    private final EvolutionLogRepository logRepository;
    private final Random random = new Random();
    
    private final AtomicBoolean isRunning = new AtomicBoolean(true);
    private final List<RecombinationResult> recentResults = new ArrayList<>();
    
    public boolean isRunning() {
        return isRunning.get();
    }
    
    public void setRunning(boolean running) {
        isRunning.set(running);
    }
    
    public List<RecombinationResult> getRecentResults() {
        return new ArrayList<>(recentResults);
    }
    
    public Fragment selectFragmentByWeight(List<Fragment> fragments) {
        if (fragments.isEmpty()) {
            return null;
        }
        
        double totalWeight = fragments.stream()
                .mapToDouble(Fragment::getWeight)
                .sum();
        
        if (totalWeight <= 0) {
            return fragments.get(random.nextInt(fragments.size()));
        }
        
        double randomValue = random.nextDouble() * totalWeight;
        double currentSum = 0;
        
        for (Fragment fragment : fragments) {
            currentSum += fragment.getWeight();
            if (currentSum >= randomValue) {
                return fragment;
            }
        }
        
        return fragments.get(fragments.size() - 1);
    }
    
    @Transactional
    public RecombinationResult recombine() {
        List<Fragment> activeFragments = fragmentService.getActiveFragments();
        
        if (activeFragments.size() < 2) {
            log.warn("Not enough active fragments to recombine. Current count: {}", activeFragments.size());
            return null;
        }
        
        Fragment a = selectFragmentByWeight(activeFragments);
        Fragment b;
        
        do {
            b = selectFragmentByWeight(activeFragments);
        } while (a.getId().equals(b.getId()) && activeFragments.size() > 1);
        
        if (a.getId().equals(b.getId())) {
            log.warn("Could not find two different fragments");
            return null;
        }
        
        String combinationType = random.nextBoolean() ? "SIMPLE_CONCAT" : "TEMPLATE";
        String newContent = generateNewContent(a.getContent(), b.getContent(), combinationType);
        double newWeight = (a.getWeight() + b.getWeight()) / 2;
        String newTags = mergeTags(a.getTags(), b.getTags());
        
        Fragment newFragment = fragmentService.createFragment(newContent, newTags, newWeight);
        
        EvolutionRelation relation = new EvolutionRelation();
        relation.setParentAId(a.getId());
        relation.setParentBId(b.getId());
        relation.setChildId(newFragment.getId());
        relationRepository.save(relation);
        
        EvolutionLog evolutionLog = new EvolutionLog();
        evolutionLog.setFragmentAId(a.getId());
        evolutionLog.setFragmentAContent(a.getContent());
        evolutionLog.setFragmentBId(b.getId());
        evolutionLog.setFragmentBContent(b.getContent());
        evolutionLog.setNewFragmentId(newFragment.getId());
        evolutionLog.setNewFragmentContent(newContent);
        evolutionLog.setNewFragmentWeight(newWeight);
        evolutionLog.setCombinationType(combinationType);
        logRepository.save(evolutionLog);
        
        fragmentService.incrementActiveScore(a.getId());
        fragmentService.incrementActiveScore(b.getId());
        
        RecombinationResult result = new RecombinationResult();
        result.setFragmentA(a);
        result.setFragmentB(b);
        result.setNewFragment(newFragment);
        result.setCombinationType(combinationType);
        
        synchronized (recentResults) {
            recentResults.add(0, result);
            if (recentResults.size() > 20) {
                recentResults.remove(recentResults.size() - 1);
            }
        }
        
        log.info("Recombined: [{}] + [{}] -> [{}] (type: {})", 
                a.getContent(), b.getContent(), newContent, combinationType);
        
        return result;
    }
    
    private String generateNewContent(String a, String b, String type) {
        if ("SIMPLE_CONCAT".equals(type)) {
            return a + " | " + b;
        } else {
            String[] templates = {
                    "当「{A}」遇到「{B}」",
                    "从「{A}」到「{B}」的旅程",
                    "「{A}」与「{B}」的融合",
                    "基于「{A}」思考「{B}」",
                    "「{A}」启发下的「{B}」新视角",
                    "连接「{A}」与「{B}」的桥梁",
                    "「{A}」重塑了「{B}」",
                    "「{B}」因「{A}」而改变"
            };
            String template = templates[random.nextInt(templates.length)];
            return template.replace("{A}", a).replace("{B}", b);
        }
    }
    
    private String mergeTags(String tagsA, String tagsB) {
        StringBuilder result = new StringBuilder();
        if (tagsA != null && !tagsA.isEmpty()) {
            result.append(tagsA);
        }
        if (tagsB != null && !tagsB.isEmpty()) {
            if (!result.isEmpty()) {
                result.append(",");
            }
            result.append(tagsB);
        }
        return result.toString();
    }
    
    @lombok.Data
    public static class RecombinationResult {
        private Fragment fragmentA;
        private Fragment fragmentB;
        private Fragment newFragment;
        private String combinationType;
    }
}
