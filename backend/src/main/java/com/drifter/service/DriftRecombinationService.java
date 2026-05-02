package com.drifter.service;

import com.drifter.entity.EvolutionLog;
import com.drifter.entity.EvolutionRelation;
import com.drifter.entity.Fragment;
import com.drifter.entity.Fragment.FragmentType;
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
    private static final List<String> RANDOM_WORDS = Arrays.asList(
        "奇妙", "神秘", "未知", "可能", "也许", "或者", "然而", "因此", "于是", "然后",
        "某个", "一种", "一些", "许多", "很少", "经常", "偶尔", "突然", "渐渐", "慢慢",
        "东西", "事物", "情况", "状态", "方式", "方法", "结果", "过程", "目标", "方向"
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
    
    public Fragment selectFragmentByWeight(List<Fragment> fragments) {
        if (fragments.isEmpty()) {
            return null;
        }
        
        double totalWeight = fragments.stream()
                .mapToDouble(f -> f.getWeight() * getTypeWeightMultiplier(f.getType()))
                .sum();
        
        if (totalWeight <= 0) {
            return fragments.get(random.nextInt(fragments.size()));
        }
        
        double randomValue = random.nextDouble() * totalWeight;
        double currentSum = 0;
        
        for (Fragment fragment : fragments) {
            currentSum += fragment.getWeight() * getTypeWeightMultiplier(fragment.getType());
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
                log.info("Eliminated fragment #{} (survivalScore: {})", 
                        fragment.getId(), fragment.getSurvivalScore());
            } else {
                fragment.setSurvivalScore(Math.max(0, fragment.getSurvivalScore() - 10));
                fragment.setWeight(Math.max(0.1, fragment.getWeight() * 0.8));
                fragmentService.saveFragment(fragment);
                log.info("Weakened fragment #{} (survivalScore: {}, weight: {})", 
                        fragment.getId(), fragment.getSurvivalScore(), fragment.getWeight());
            }
        }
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
        
        boolean isMutated = random.nextDouble() < MUTATION_PROBABILITY;
        FragmentType newType = FragmentType.NORMAL;
        
        if (isMutated) {
            newContent = applyMutation(newContent);
            newType = FragmentType.MUTATED;
            log.info("Mutation applied to new fragment");
        }
        
        double newWeight = (a.getWeight() + b.getWeight()) / 2;
        if (isMutated) {
            newWeight *= 0.8;
        }
        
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
        newFragment = fragmentService.saveFragment(newFragment);
        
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
        
        performElimination();
        
        RecombinationResult result = new RecombinationResult();
        result.setFragmentA(a);
        result.setFragmentB(b);
        result.setNewFragment(newFragment);
        result.setCombinationType(combinationType);
        result.setIsMutated(isMutated);
        result.setNoiseFragment(noiseFragment);
        
        synchronized (recentResults) {
            recentResults.add(0, result);
            if (recentResults.size() > 20) {
                recentResults.remove(recentResults.size() - 1);
            }
        }
        
        log.info("Recombined: [{}] + [{}] -> [{}] (type: {}, mutated: {}, gen: {})", 
                a.getContent(), b.getContent(), newContent, combinationType, isMutated, newGeneration);
        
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
    }
}
