package com.drifter.service;

import com.drifter.entity.Fragment;
import com.drifter.repository.FragmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FragmentService {
    
    private final FragmentRepository fragmentRepository;
    
    public List<Fragment> getAllFragments() {
        return fragmentRepository.findByIsDisabledFalseOrderByCreatedAtDesc();
    }
    
    public List<Fragment> getActiveFragments() {
        return fragmentRepository.findAllActive();
    }
    
    public Optional<Fragment> getFragmentById(Long id) {
        return fragmentRepository.findById(id);
    }
    
    @Transactional
    public Fragment createFragment(String content, String tags, Double weight) {
        return createFragment(content, tags, weight, Fragment.Faction.NEUTRAL);
    }
    
    @Transactional
    public Fragment createFragment(String content, String tags, Double weight, Fragment.Faction faction) {
        Fragment fragment = new Fragment();
        fragment.setContent(content);
        fragment.setTags(tags);
        fragment.setWeight(weight != null ? weight : 1.0);
        fragment.setActiveScore(0);
        fragment.setSurvivalScore(50.0);
        fragment.setGeneration(1);
        fragment.setIsMutated(false);
        fragment.setType(Fragment.FragmentType.NORMAL);
        fragment.setIsDisabled(false);
        fragment.setFaction(faction != null ? faction : Fragment.Faction.NEUTRAL);
        fragment.setInfluenceScore(0.0);
        return fragmentRepository.save(fragment);
    }
    
    @Transactional
    public Fragment saveFragment(Fragment fragment) {
        return fragmentRepository.save(fragment);
    }
    
    @Transactional
    public boolean deleteFragment(Long id) {
        if (fragmentRepository.existsById(id)) {
            fragmentRepository.deleteById(id);
            return true;
        }
        return false;
    }
    
    @Transactional
    public Fragment increaseWeight(Long id) {
        Optional<Fragment> optional = fragmentRepository.findById(id);
        if (optional.isPresent()) {
            Fragment fragment = optional.get();
            fragment.setWeight(fragment.getWeight() + 1);
            return fragmentRepository.save(fragment);
        }
        return null;
    }
    
    @Transactional
    public Fragment decreaseWeight(Long id) {
        Optional<Fragment> optional = fragmentRepository.findById(id);
        if (optional.isPresent()) {
            Fragment fragment = optional.get();
            fragment.setWeight(Math.max(0.1, fragment.getWeight() - 1));
            return fragmentRepository.save(fragment);
        }
        return null;
    }
    
    @Transactional
    public Fragment setDisabled(Long id, boolean disabled) {
        Optional<Fragment> optional = fragmentRepository.findById(id);
        if (optional.isPresent()) {
            Fragment fragment = optional.get();
            fragment.setIsDisabled(disabled);
            return fragmentRepository.save(fragment);
        }
        return null;
    }
    
    @Transactional
    public void incrementActiveScore(Long id) {
        Optional<Fragment> optional = fragmentRepository.findById(id);
        if (optional.isPresent()) {
            Fragment fragment = optional.get();
            fragment.setActiveScore(fragment.getActiveScore() + 1);
            fragment.setLastUsedAt(LocalDateTime.now());
            fragmentRepository.save(fragment);
        }
    }
    
    @Transactional
    public void decayUnusedWeights() {
        List<Fragment> fragments = fragmentRepository.findAll();
        LocalDateTime threshold = LocalDateTime.now().minusDays(3);
        
        for (Fragment fragment : fragments) {
            if (fragment.getLastUsedAt() == null) {
                if (fragment.getCreatedAt().isBefore(threshold)) {
                    fragment.setWeight(Math.max(0.1, fragment.getWeight() * 0.95));
                }
            } else if (fragment.getLastUsedAt().isBefore(threshold)) {
                fragment.setWeight(Math.max(0.1, fragment.getWeight() * 0.95));
            }
        }
        fragmentRepository.saveAll(fragments);
    }
}
