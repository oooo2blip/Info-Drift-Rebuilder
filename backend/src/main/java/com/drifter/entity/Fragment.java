package com.drifter.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "fragments")
public class Fragment {
    
    public enum FragmentType {
        NORMAL,
        MUTATED,
        NOISE,
        CORE
    }
    
    public enum Faction {
        A,
        B,
        NEUTRAL
    }
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;
    
    private String tags;
    
    @Column(nullable = false)
    private Double weight = 1.0;
    
    @Column(nullable = false)
    private Integer activeScore = 0;
    
    @Column(nullable = false)
    private Double survivalScore = 50.0;
    
    @Column(nullable = false)
    private Integer generation = 1;
    
    @Column(nullable = false)
    private Boolean isMutated = false;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FragmentType type = FragmentType.NORMAL;
    
    @Column(nullable = false)
    private Boolean isDisabled = false;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Faction faction = Faction.NEUTRAL;
    
    @Column(nullable = false)
    private Double influenceScore = 0.0;
    
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    private LocalDateTime lastUsedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
