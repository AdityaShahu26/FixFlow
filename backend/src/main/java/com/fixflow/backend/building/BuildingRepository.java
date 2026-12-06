package com.fixflow.backend.building;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BuildingRepository extends JpaRepository<Building , Long> {

    List<Building> findBySocietyIdOrderByNameAsc(Long societyId);

    boolean existsBySocietyIdAndName(Long societyId, String name);
}
