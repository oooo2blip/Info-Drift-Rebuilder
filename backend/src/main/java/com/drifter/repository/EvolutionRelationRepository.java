package com.drifter.repository;

import com.drifter.entity.EvolutionRelation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EvolutionRelationRepository extends JpaRepository<EvolutionRelation, Long> {
    
    List<EvolutionRelation> findByChildId(Long childId);
    
    List<EvolutionRelation> findByParentAIdOrParentBId(Long parentAId, Long parentBId);
}
