package com.fixflow.backend.property;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApartmentRepository  extends JpaRepository<Apartment,Long> {

    boolean existsByBuildingIdAndFlatNumber(Long buildingId, String flatNumber);

    List<Apartment> findByBuildingIdOrderByFlatNumberAsc(Long buildingId);
}
