package com.fixflow.backend.property;

import com.fixflow.backend.building.Building;
import com.fixflow.backend.building.BuildingRepository;
import com.fixflow.backend.exception.ApartmentFlatNumberAlreadyExistsException;
import com.fixflow.backend.exception.BuildingNotFoundException;
import com.fixflow.backend.membership.SocietyAccessService;
import com.fixflow.backend.property.dto.ApartmentResponse;
import com.fixflow.backend.property.dto.CreateApartmentRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ApartmentService {

    private final ApartmentRepository apartmentRepository;
    private final BuildingRepository buildingRepository;
    private final SocietyAccessService societyAccessService;

    public ApartmentService(
            ApartmentRepository apartmentRepository,
            BuildingRepository buildingRepository,
            SocietyAccessService societyAccessService) {
        this.apartmentRepository = apartmentRepository;
        this.buildingRepository = buildingRepository;
        this.societyAccessService = societyAccessService;
    }

    @Transactional
    public ApartmentResponse create(
            Long userId, Long societyId, Long buildingId, CreateApartmentRequest request) {

        // 1. Permission first
        societyAccessService.requireActiveManager(userId, societyId);

        // 2. The building must exist AND belong to this society.
        //    The same 404 covers "doesn't exist" and "belongs to another society".
        Building building = buildingRepository.findByIdAndSocietyId(buildingId, societyId)
                .orElseThrow(() -> new BuildingNotFoundException("Building not found"));

        // 3. Normalize and check for a duplicate flat in this building
        String flatNumber = request.flatNumber().trim();

        if (apartmentRepository.existsByBuildingIdAndFlatNumber(buildingId, flatNumber)) {
            throw new ApartmentFlatNumberAlreadyExistsException(
                    "An apartment with this flat number already exists in this building");
        }

        // 4. Save
        try {
            Apartment saved = apartmentRepository.saveAndFlush(
                    new Apartment(building, flatNumber, request.floorNumber()));
            return ApartmentResponse.from(saved);
        } catch (DataIntegrityViolationException e) {
            throw new ApartmentFlatNumberAlreadyExistsException(
                    "An apartment with this flat number already exists in this building");
        }
    }

    @Transactional(readOnly = true)
    public List<ApartmentResponse> list(Long userId, Long societyId, Long buildingId) {

        societyAccessService.requireActiveManager(userId, societyId);

        buildingRepository.findByIdAndSocietyId(buildingId, societyId)
                .orElseThrow(() -> new BuildingNotFoundException("Building not found"));

        return apartmentRepository.findByBuildingIdOrderByFlatNumberAsc(buildingId)
                .stream()
                .map(ApartmentResponse::from)
                .toList();
    }
}