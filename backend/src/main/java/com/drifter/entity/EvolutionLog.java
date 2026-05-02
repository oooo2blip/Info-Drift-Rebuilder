package com.drifter.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "evolution_logs")
public class EvolutionLog {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long fragmentAId;
    
    private String fragmentAContent;
    
    @Column(nullable = false)
    private Long fragmentBId;
    
    private String fragmentBContent;
    
    @Column(nullable = false)
    private Long newFragmentId;
    
    private String newFragmentContent;
    
    private Double newFragmentWeight;
    
    private String combinationType;
    
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
