package com.fixflow.backend.property;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApartmentRepository  extends JpaRepository<Apartment,Long> {

    boolean existsByBuildingIdAndFlatNumber(Long buildingId, String flatNumber);

    List<Apartment> findByBuildingIdOrderByFlatNumberAsc(Long buildingId);

    Optional<Apartment> findByBuildingIdAndFlatNumber(Long buildingId, String flatNumber);

    boolean existsByIdAndSocietyId(Long id, Long societyId);

}
