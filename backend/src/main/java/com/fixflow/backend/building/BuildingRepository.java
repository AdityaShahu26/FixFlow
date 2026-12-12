package com.fixflow.backend.building;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BuildingRepository extends JpaRepository<Building , Long> {

    List<Building> findBySocietyIdOrderByNameAsc(Long societyId);

    boolean existsBySocietyIdAndName(Long societyId, String name);

    Optional<Building> findByIdAndSocietyId(Long id, Long societyId);

    Optional<Building> findBySocietyIdAndName(Long societyId, String name);
}
