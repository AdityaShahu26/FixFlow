package com.fixflow.backend.property;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApartmentRepository  extends JpaRepository<Apartment,Long> {

    boolean existsByBuildingIdAndFlatNumber(Long buildingId, String flatNumber);

}
