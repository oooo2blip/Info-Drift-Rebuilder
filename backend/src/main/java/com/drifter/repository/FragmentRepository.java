package com.drifter.repository;

import com.drifter.entity.Fragment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FragmentRepository extends JpaRepository<Fragment, Long> {
    
    List<Fragment> findByIsDisabledFalseOrderByCreatedAtDesc();
    
    @Query("SELECT f FROM Fragment f WHERE f.isDisabled = false ORDER BY f.weight DESC")
    List<Fragment> findActiveFragmentsOrderByWeight();
    
    @Query("SELECT f FROM Fragment f WHERE f.isDisabled = false ORDER BY f.weight DESC")
    List<Fragment> findAllActive();
}
