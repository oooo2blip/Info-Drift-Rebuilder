package com.drifter.scheduler;

import com.drifter.service.DriftRecombinationService;
import com.drifter.service.FragmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DriftScheduler {
    
    private final DriftRecombinationService driftService;
    private final FragmentService fragmentService;
    
    @Value("${drifter.schedule.enabled:true}")
    private boolean scheduleEnabled;
    
    @Scheduled(fixedRateString = "${drifter.schedule.interval:5000}")
    public void executeDrift() {
        if (!scheduleEnabled) {
            return;
        }
        
        if (!driftService.isRunning()) {
            log.debug("Drift is paused, skipping execution");
            return;
        }
        
        try {
            driftService.recombine();
        } catch (Exception e) {
            log.error("Error during drift recombination", e);
        }
    }
    
    @Scheduled(cron = "0 0 2 * * ?")
    public void executeWeightDecay() {
        try {
            log.info("Executing weight decay for unused fragments");
            fragmentService.decayUnusedWeights();
        } catch (Exception e) {
            log.error("Error during weight decay", e);
        }
    }
}
