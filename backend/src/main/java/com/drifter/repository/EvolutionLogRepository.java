package com.drifter.repository;

import com.drifter.entity.EvolutionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EvolutionLogRepository extends JpaRepository<EvolutionLog, Long> {
    
    List<EvolutionLog> findAllByOrderByCreatedAtDesc();
    
    List<EvolutionLog> findTop20ByOrderByCreatedAtDesc();
}
