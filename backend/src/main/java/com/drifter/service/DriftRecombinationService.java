package com.drifter.service;

import com.drifter.entity.EvolutionLog;
import com.drifter.entity.EvolutionRelation;
import com.drifter.entity.Fragment;
import com.drifter.entity.Fragment.FragmentType;
import com.drifter.entity.Fragment.Faction;
import com.drifter.repository.EvolutionLogRepository;
import com.drifter.repository.EvolutionRelationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DriftRecombinationService {
    
    private final FragmentService fragmentService;
    private final EvolutionRelationRepository relationRepository;
    private final EvolutionLogRepository logRepository;
    private final Random random = new Random();
    
    private static final double MUTATION_PROBABILITY = 0.10;
    private static final int NOISE_INJECTION_INTERVAL = 5;
    private static final double ELIMINATION_PERCENTAGE = 0.10;
    
    private static final double FACTION_PREFERENCE_BOOST = 1.5;
    private static final double CONFLICT_PROBABILITY = 0.50;
    private static final double ASSIMILATION_THRESHOLD = 0.7;
    private static final double ASSIMILATION_PROBABILITY = 0.30;
    
    private static final List<String> RANDOM_WORDS = Arrays.asList(
        "奇妙", "神秘", "未知", "可能", "也许", "或者", "然而", "因此", "于是", "然后",
        "某个", "一种", "一些", "许多", "很少", "经常", "偶尔", "突然", "渐渐", "慢慢",
        "东西", "事物", "情况", "状态", "方式", "方法", "结果", "过程", "目标", "方向"
    );
    
    private static final List<String> OPPOSITE_TEMPLATES = Arrays.asList(
        "虽然「{A}」，但实际上「{B}」",
        "「{A}」的对立面是「{B}」",
        "不同于「{A}」，「{B}」才是真相",
        "「{A}」或许正确，但「{B}」提供了另一种视角",
        "当「{A}」成为主流，「{B}」开始被忽视",
        "「{A}」与「{B}」形成了鲜明的对比",
        "表面上是「{A}」，实则是「{B}」",
        "「{A}」的主张遭到「{B}」的挑战"
    );
    
    private final AtomicBoolean isRunning = new AtomicBoolean(true);
    private final List<RecombinationResult> recentResults = new ArrayList<>();
    private final AtomicInteger recombinationCount = new AtomicInteger(0);
    
    public boolean isRunning() {
        return isRunning.get();
    }
    
    public void setRunning(boolean running) {
        isRunning.set(running);
    }
    
    public List<RecombinationResult> getRecentResults() {
        return new ArrayList<>(recentResults);
    }
    
    private double getTypeWeightMultiplier(FragmentType type) {
        return switch (type) {
            case CORE -> 2.0;
            case NORMAL -> 1.0;
            case MUTATED -> 0.7;
            case NOISE -> 0.3;
        };
    }
    
    private double getFactionWeightMultiplier(Fragment fragment, Faction targetFaction) {
        if (targetFaction == Faction.NEUTRAL || fragment.getFaction() == Faction.NEUTRAL) {
            return 1.0;
        }
        if (fragment.getFaction() == targetFaction) {
            return FACTION_PREFERENCE_BOOST;
        }
        return 1.0;
    }
    
    private Faction selectDominantFaction(List<Fragment> fragments) {
        long countA = fragments.stream().filter(f -> f.getFaction() == Faction.A).count();
        long countB = fragments.stream().filter(f -> f.getFaction() == Faction.B).count();
        long countNeutral = fragments.stream().filter(f -> f.getFaction() == Faction.NEUTRAL).count();
        
        if (countA == 0 && countB == 0) {
            return Faction.NEUTRAL;
        }
        
        if (countA > countB) {
            return Faction.A;
        } else if (countB > countA) {
            return Faction.B;
        } else {
            return random.nextBoolean() ? Faction.A : Faction.B;
        }
    }
    
    public Fragment selectFragmentByWeight(List<Fragment> fragments) {
        return selectFragmentByWeight(fragments, Faction.NEUTRAL);
    }
    
    public Fragment selectFragmentByWeight(List<Fragment> fragments, Faction preferredFaction) {
        if (fragments.isEmpty()) {
            return null;
        }
        
        Faction dominantFaction = (preferredFaction == Faction.NEUTRAL) 
            ? selectDominantFaction(fragments) 
            : preferredFaction;
        
        double totalWeight = fragments.stream()
                .mapToDouble(f -> f.getWeight() 
                    * getTypeWeightMultiplier(f.getType())
                    * getFactionWeightMultiplier(f, dominantFaction))
                .sum();
        
        if (totalWeight <= 0) {
            return fragments.get(random.nextInt(fragments.size()));
        }
        
        double randomValue = random.nextDouble() * totalWeight;
        double currentSum = 0;
        
        for (Fragment fragment : fragments) {
            currentSum += fragment.getWeight() 
                * getTypeWeightMultiplier(fragment.getType())
                * getFactionWeightMultiplier(fragment, dominantFaction);
            if (currentSum >= randomValue) {
                return fragment;
            }
        }
        
        return fragments.get(fragments.size() - 1);
    }
    
    @lombok.Data
    @lombok.AllArgsConstructor
    private static class Token {
        enum Type { WORD, PUNCTUATION, WHITESPACE }
        private Type type;
        private String value;
        private int originalIndex;
    }
    
    private String applyMutation(String content) {
        List<Token> tokens = tokenize(content);
        List<Token> wordTokens = tokens.stream()
                .filter(t -> t.getType() == Token.Type.WORD)
                .collect(Collectors.toList());
        
        if (wordTokens.size() < 2) {
            return content;
        }
        
        int mutationType = random.nextInt(3);
        
        return switch (mutationType) {
            case 0 -> deleteRandomWord(tokens, wordTokens);
            case 1 -> rearrangeWords(tokens, wordTokens);
            case 2 -> insertRandomWord(tokens, wordTokens);
            default -> content;
        };
    }
    
    private List<Token> tokenize(String content) {
        List<Token> tokens = new ArrayList<>();
        StringBuilder currentWord = new StringBuilder();
        int index = 0;
        
        for (char c : content.toCharArray()) {
            if (Character.isWhitespace(c)) {
                if (currentWord.length() > 0) {
                    tokens.add(new Token(Token.Type.WORD, currentWord.toString(), index++));
                    currentWord = new StringBuilder();
                }
                tokens.add(new Token(Token.Type.WHITESPACE, String.valueOf(c), -1));
            } else if (isPunctuation(c)) {
                if (currentWord.length() > 0) {
                    tokens.add(new Token(Token.Type.WORD, currentWord.toString(), index++));
                    currentWord = new StringBuilder();
                }
                tokens.add(new Token(Token.Type.PUNCTUATION, String.valueOf(c), -1));
            } else {
                currentWord.append(c);
            }
        }
        
        if (currentWord.length() > 0) {
            tokens.add(new Token(Token.Type.WORD, currentWord.toString(), index));
        }
        
        return tokens;
    }
    
    private String reconstruct(List<Token> tokens) {
        StringBuilder result = new StringBuilder();
        for (Token token : tokens) {
            result.append(token.getValue());
        }
        return result.toString();
    }
    
    private boolean isPunctuation(char c) {
        return "，。、；：""''（）【】《》！？、,.!?;:'\"()[]{}".indexOf(c) != -1;
    }
    
    private String deleteRandomWord(List<Token> tokens, List<Token> wordTokens) {
        if (wordTokens.size() <= 1) {
            return reconstruct(tokens);
        }
        
        Token wordToRemove = wordTokens.get(random.nextInt(wordTokens.size()));
        
        List<Token> result = new ArrayList<>();
        boolean removed = false;
        int wordIndex = 0;
        
        for (Token token : tokens) {
            if (token.getType() == Token.Type.WORD) {
                if (!removed && token.getOriginalIndex() == wordToRemove.getOriginalIndex()) {
                    removed = true;
                } else {
                    Token newToken = new Token(token.getType(), token.getValue(), wordIndex++);
                    result.add(newToken);
                }
            } else {
                result.add(token);
            }
        }
        
        return reconstruct(result);
    }
    
    private String rearrangeWords(List<Token> tokens, List<Token> wordTokens) {
        if (wordTokens.size() < 3) {
            return reconstruct(tokens);
        }
        
        int wordCount = wordTokens.size();
        int rangeSize = Math.min(4, wordCount);
        int startIdx = random.nextInt(wordCount - rangeSize + 1);
        int endIdx = startIdx + rangeSize;
        
        List<Token> subList = new ArrayList<>(wordTokens.subList(startIdx, endIdx));
        java.util.Collections.shuffle(subList, random);
        
        List<Token> newWordTokens = new ArrayList<>(wordTokens);
        for (int i = startIdx; i < endIdx; i++) {
            Token shuffledToken = subList.get(i - startIdx);
            newWordTokens.set(i, new Token(Token.Type.WORD, shuffledToken.getValue(), i));
        }
        
        for (int i = 0; i < newWordTokens.size(); i++) {
            if (i < startIdx || i >= endIdx) {
                newWordTokens.set(i, new Token(Token.Type.WORD, newWordTokens.get(i).getValue(), i));
            }
        }
        
        List<Token> result = new ArrayList<>();
        int wordIndex = 0;
        
        for (Token token : tokens) {
            if (token.getType() == Token.Type.WORD) {
                if (wordIndex < newWordTokens.size()) {
                    result.add(newWordTokens.get(wordIndex));
                }
                wordIndex++;
            } else {
                result.add(token);
            }
        }
        
        return reconstruct(result);
    }
    
    private String insertRandomWord(List<Token> tokens, List<Token> wordTokens) {
        if (wordTokens.isEmpty()) {
            return reconstruct(tokens);
        }
        
        String randomWord = RANDOM_WORDS.get(random.nextInt(RANDOM_WORDS.size()));
        int insertWordPos = random.nextInt(wordTokens.size() + 1);
        
        List<Token> result = new ArrayList<>();
        int wordIndex = 0;
        boolean inserted = false;
        
        for (Token token : tokens) {
            if (token.getType() == Token.Type.WORD) {
                if (!inserted && wordIndex == insertWordPos) {
                    result.add(new Token(Token.Type.WORD, randomWord, wordIndex++));
                    inserted = true;
                }
                result.add(new Token(token.getType(), token.getValue(), wordIndex++));
            } else {
                result.add(token);
            }
        }
        
        if (!inserted) {
            result.add(new Token(Token.Type.WORD, randomWord, wordIndex));
        }
        
        return reconstruct(result);
    }
    
    private Fragment createNoiseFragment() {
        List<String> noisePatterns = Arrays.asList(
            "一些无意义的文字组合",
            "随机生成的噪音内容",
            "这是一个低质量碎片",
            "混乱的信息碎片",
            "无意义的字符串"
        );
        
        String noiseContent = noisePatterns.get(random.nextInt(noisePatterns.size())) 
                + " #" + random.nextInt(1000);
        
        Fragment noiseFragment = fragmentService.createFragment(
            noiseContent,
            "噪音",
            0.3
        );
        
        noiseFragment.setType(FragmentType.NOISE);
        noiseFragment.setSurvivalScore(10.0);
        noiseFragment.setGeneration(1);
        noiseFragment.setFaction(Faction.NEUTRAL);
        noiseFragment.setInfluenceScore(0.0);
        
        return fragmentService.saveFragment(noiseFragment);
    }
    
    @Transactional
    public void performElimination() {
        List<Fragment> allFragments = fragmentService.getAllFragments();
        
        if (allFragments.size() < 5) {
            return;
        }
        
        List<Fragment> sortedBySurvival = allFragments.stream()
                .filter(f -> f.getType() != FragmentType.CORE)
                .sorted(Comparator.comparingDouble(Fragment::getSurvivalScore))
                .collect(Collectors.toList());
        
        int eliminateCount = Math.max(1, (int) (sortedBySurvival.size() * ELIMINATION_PERCENTAGE));
        
        for (int i = 0; i < eliminateCount && i < sortedBySurvival.size(); i++) {
            Fragment fragment = sortedBySurvival.get(i);
            
            if (random.nextDouble() < 0.3) {
                fragmentService.deleteFragment(fragment.getId());
                log.info("Eliminated fragment #{} (survivalScore: {}, faction: {})", 
                        fragment.getId(), fragment.getSurvivalScore(), fragment.getFaction());
            } else {
                fragment.setSurvivalScore(Math.max(0, fragment.getSurvivalScore() - 10));
                fragment.setWeight(Math.max(0.1, fragment.getWeight() * 0.8));
                fragmentService.saveFragment(fragment);
                log.info("Weakened fragment #{} (survivalScore: {}, weight: {}, faction: {})", 
                        fragment.getId(), fragment.getSurvivalScore(), fragment.getWeight(), fragment.getFaction());
            }
        }
    }
    
    private Faction determineChildFaction(Faction factionA, Faction factionB) {
        if (factionA == factionB) {
            return factionA;
        }
        
        if (factionA == Faction.NEUTRAL) {
            return factionB;
        }
        if (factionB == Faction.NEUTRAL) {
            return factionA;
        }
        
        if (random.nextBoolean()) {
            return random.nextBoolean() ? Faction.A : Faction.B;
        } else {
            return Faction.NEUTRAL;
        }
    }
    
    private boolean isFactionConflict(Faction factionA, Faction factionB) {
        return (factionA == Faction.A && factionB == Faction.B) 
            || (factionA == Faction.B && factionB == Faction.A);
    }
    
    private String generateConflictContent(String a, String b) {
        String template = OPPOSITE_TEMPLATES.get(random.nextInt(OPPOSITE_TEMPLATES.size()));
        return template.replace("{A}", a).replace("{B}", b);
    }
    
    private double calculateWeightWithConflict(double baseWeight, boolean isConflict) {
        if (!isConflict) {
            return baseWeight;
        }
        
        double fluctuation = (random.nextDouble() - 0.5) * 0.6;
        return Math.max(0.1, baseWeight * (1 + fluctuation));
    }
    
    private double calculateContentWeightMultiplier(Faction factionA, Faction factionB, Faction childFaction) {
        if (factionA == factionB && factionA != Faction.NEUTRAL) {
            return 1.2;
        }
        
        if (childFaction == Faction.NEUTRAL) {
            return 1.0;
        }
        
        return 1.0;
    }
    
    @Transactional
    public void performAssimilation(List<Fragment> allFragments) {
        List<Fragment> highInfluenceFragments = allFragments.stream()
            .filter(f -> f.getInfluenceScore() >= ASSIMILATION_THRESHOLD)
            .filter(f -> f.getFaction() != Faction.NEUTRAL)
            .sorted(Comparator.comparingDouble(Fragment::getInfluenceScore).reversed())
            .limit(3)
            .collect(Collectors.toList());
        
        for (Fragment influencer : highInfluenceFragments) {
            Faction influencerFaction = influencer.getFaction();
            double influencePower = influencer.getInfluenceScore() * ASSIMILATION_PROBABILITY;
            
            List<Fragment> potentialTargets = allFragments.stream()
                .filter(f -> !f.getId().equals(influencer.getId()))
                .filter(f -> f.getFaction() != influencerFaction)
                .filter(f -> f.getType() != FragmentType.CORE)
                .collect(Collectors.toList());
            
            for (Fragment target : potentialTargets) {
                if (random.nextDouble() < influencePower) {
                    Faction originalFaction = target.getFaction();
                    target.setFaction(influencerFaction);
                    target.setInfluenceScore(Math.min(1.0, target.getInfluenceScore() + 0.1));
                    fragmentService.saveFragment(target);
                    log.info("Assimilation: Fragment #{} ({}) was assimilated by Fragment #{} into faction {}",
                        target.getId(), originalFaction, influencer.getId(), influencerFaction);
                }
            }
        }
    }
    
    private void updateInfluenceScores(Fragment a, Fragment b, Fragment child, boolean isConflict) {
        double influenceChangeA = 0.05;
        double influenceChangeB = 0.05;
        double influenceChangeChild = 0.1;
        
        if (isConflict) {
            influenceChangeA *= 1.5;
            influenceChangeB *= 1.5;
            influenceChangeChild *= 1.5;
        }
        
        if (a.getFaction() == child.getFaction() && a.getFaction() != Faction.NEUTRAL) {
            a.setInfluenceScore(Math.min(1.0, a.getInfluenceScore() + influenceChangeA));
        }
        if (b.getFaction() == child.getFaction() && b.getFaction() != Faction.NEUTRAL) {
            b.setInfluenceScore(Math.min(1.0, b.getInfluenceScore() + influenceChangeB));
        }
        
        child.setInfluenceScore(influenceChangeChild);
    }
    
    @Transactional
    public RecombinationResult recombine() {
        List<Fragment> activeFragments = fragmentService.getActiveFragments();
        
        if (activeFragments.size() < 2) {
            log.warn("Not enough active fragments to recombine. Current count: {}", activeFragments.size());
            return null;
        }
        
        Faction dominantFaction = selectDominantFaction(activeFragments);
        
        Fragment a = selectFragmentByWeight(activeFragments, dominantFaction);
        Fragment b;
        
        List<Fragment> sameFactionCandidates = activeFragments.stream()
            .filter(f -> !f.getId().equals(a.getId()))
            .filter(f -> f.getFaction() == a.getFaction() || f.getFaction() == Faction.NEUTRAL)
            .collect(Collectors.toList());
        
        if (!sameFactionCandidates.isEmpty() && random.nextDouble() < 0.7) {
            b = selectFragmentByWeight(sameFactionCandidates, a.getFaction());
        } else {
            do {
                b = selectFragmentByWeight(activeFragments, dominantFaction);
            } while (a.getId().equals(b.getId()) && activeFragments.size() > 1);
        }
        
        if (a.getId().equals(b.getId())) {
            log.warn("Could not find two different fragments");
            return null;
        }
        
        boolean isConflict = isFactionConflict(a.getFaction(), b.getFaction());
        boolean generateConflictFragment = isConflict && random.nextDouble() < CONFLICT_PROBABILITY;
        
        String combinationType = generateConflictFragment ? "CONFLICT" : 
            (random.nextBoolean() ? "SIMPLE_CONCAT" : "TEMPLATE");
        
        String newContent;
        if (generateConflictFragment) {
            newContent = generateConflictContent(a.getContent(), b.getContent());
            log.info("Conflict fragment generated between faction {} and {}", a.getFaction(), b.getFaction());
        } else {
            newContent = generateNewContent(a.getContent(), b.getContent(), combinationType);
        }
        
        double contentWeightMultiplier = calculateContentWeightMultiplier(
            a.getFaction(), b.getFaction(), determineChildFaction(a.getFaction(), b.getFaction()));
        
        boolean isMutated = random.nextDouble() < MUTATION_PROBABILITY;
        FragmentType newType = FragmentType.NORMAL;
        
        if (isMutated) {
            newContent = applyMutation(newContent);
            newType = FragmentType.MUTATED;
            log.info("Mutation applied to new fragment");
        }
        
        double baseWeight = (a.getWeight() + b.getWeight()) / 2 * contentWeightMultiplier;
        double newWeight = calculateWeightWithConflict(baseWeight, generateConflictFragment);
        
        if (isMutated) {
            newWeight *= 0.8;
        }
        
        Faction newFaction = determineChildFaction(a.getFaction(), b.getFaction());
        
        String newTags = mergeTags(a.getTags(), b.getTags());
        int newGeneration = Math.max(a.getGeneration(), b.getGeneration()) + 1;
        
        double newSurvivalScore = (a.getSurvivalScore() + b.getSurvivalScore()) / 2;
        if (isMutated) {
            newSurvivalScore *= 0.9;
        }
        
        Fragment newFragment = fragmentService.createFragment(newContent, newTags, newWeight);
        newFragment.setGeneration(newGeneration);
        newFragment.setIsMutated(isMutated);
        newFragment.setType(newType);
        newFragment.setSurvivalScore(newSurvivalScore);
        newFragment.setFaction(newFaction);
        
        updateInfluenceScores(a, b, newFragment, generateConflictFragment);
        
        newFragment = fragmentService.saveFragment(newFragment);
        a = fragmentService.saveFragment(a);
        b = fragmentService.saveFragment(b);
        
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
        
        a.setSurvivalScore(Math.min(100, a.getSurvivalScore() + 2));
        b.setSurvivalScore(Math.min(100, b.getSurvivalScore() + 2));
        fragmentService.saveFragment(a);
        fragmentService.saveFragment(b);
        
        int currentCount = recombinationCount.incrementAndGet();
        
        Fragment noiseFragment = null;
        if (currentCount % NOISE_INJECTION_INTERVAL == 0) {
            noiseFragment = createNoiseFragment();
            log.info("Noise fragment injected: #{}", noiseFragment.getId());
        }
        
        performAssimilation(fragmentService.getAllFragments());
        
        performElimination();
        
        RecombinationResult result = new RecombinationResult();
        result.setFragmentA(a);
        result.setFragmentB(b);
        result.setNewFragment(newFragment);
        result.setCombinationType(combinationType);
        result.setIsMutated(isMutated);
        result.setNoiseFragment(noiseFragment);
        result.setIsConflict(generateConflictFragment);
        
        synchronized (recentResults) {
            recentResults.add(0, result);
            if (recentResults.size() > 20) {
                recentResults.remove(recentResults.size() - 1);
            }
        }
        
        log.info("Recombined: [{} ({})] + [{} ({})] -> [{} ({})] (type: {}, mutated: {}, gen: {}, conflict: {})", 
                a.getContent(), a.getFaction(), b.getContent(), b.getFaction(), 
                newContent, newFaction, combinationType, isMutated, newGeneration, generateConflictFragment);
        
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
        private Boolean isMutated;
        private Fragment noiseFragment;
        private Boolean isConflict;
    }
}
