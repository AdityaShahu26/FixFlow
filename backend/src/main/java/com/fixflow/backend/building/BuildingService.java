package com.fixflow.backend.building;

import com.fixflow.backend.building.dto.BuildingResponse;
import com.fixflow.backend.building.dto.CreateBuildingRequest;
import com.fixflow.backend.exception.BuildingNameAlreadyExistsException;
import com.fixflow.backend.membership.SocietyAccessService;
import com.fixflow.backend.society.Society;
import com.fixflow.backend.society.SocietyRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BuildingService {

    private final BuildingRepository buildingRepository;
    private final SocietyRepository societyRepository;
    private final SocietyAccessService societyAccessService;

    public BuildingService(
            BuildingRepository buildingRepository,
            SocietyRepository societyRepository,
            SocietyAccessService societyAccessService) {
        this.buildingRepository = buildingRepository;
        this.societyRepository = societyRepository;
        this.societyAccessService = societyAccessService;
    }

    @Transactional
    public BuildingResponse create(Long userId, Long societyId, CreateBuildingRequest request) {

        // 1. Permission first: an outsider learns nothing else about this society
        societyAccessService.requireActiveManager(userId, societyId);

        // 2. Normalize
        String name = request.name().trim();

        // 3. Friendly duplicate check
        if (buildingRepository.existsBySocietyIdAndName(societyId, name)) {
            throw new BuildingNameAlreadyExistsException(
                    "A building with this name already exists in this society");
        }

        // 4. Save. The society exists, because the membership check just passed
        Society society = societyRepository.getReferenceById(societyId);

        try {
            Building saved = buildingRepository.saveAndFlush(new Building(society, name));
            return BuildingResponse.from(saved);
        } catch (DataIntegrityViolationException e) {
            // Two simultaneous requests both passed step 3; the unique constraint caught it
            throw new BuildingNameAlreadyExistsException(
                    "A building with this name already exists in this society");
        }
    }

    @Transactional(readOnly = true)
    public List<BuildingResponse> list(Long userId, Long societyId) {

        societyAccessService.requireActiveManager(userId, societyId);

        return buildingRepository.findBySocietyIdOrderByNameAsc(societyId)
                .stream()
                .map(BuildingResponse::from)
                .toList();
    }
}