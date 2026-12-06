package com.fixflow.backend.building;

import com.fixflow.backend.building.dto.BuildingResponse;
import com.fixflow.backend.building.dto.CreateBuildingRequest;
import com.fixflow.backend.exception.BuildingNameAlreadyExistsException;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.membership.SocietyAccessService;
import com.fixflow.backend.society.Society;
import com.fixflow.backend.society.SocietyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BuildingServiceTest {

    private static final Long USER_ID = 5L;
    private static final Long SOCIETY_ID = 3L;

    @Mock
    private BuildingRepository buildingRepository;

    @Mock
    private SocietyRepository societyRepository;

    @Mock
    private SocietyAccessService societyAccessService;

    @InjectMocks
    private BuildingService buildingService;

    private Society society() {
        return new Society("Green Valley", "MH/PUN/2024/1234",
                "Plot 12", "Pune", "Maharashtra", "411045");
    }

    @Test
    void create_shouldTrimNameAndSaveBuilding() {

        when(societyRepository.getReferenceById(SOCIETY_ID)).thenReturn(society());
        when(buildingRepository.saveAndFlush(any(Building.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BuildingResponse response = buildingService.create(
                USER_ID, SOCIETY_ID, new CreateBuildingRequest("  Tower A  "));

        assertEquals("Tower A", response.name());

        ArgumentCaptor<Building> captor = ArgumentCaptor.forClass(Building.class);
        verify(buildingRepository).saveAndFlush(captor.capture());
        assertEquals("Tower A", captor.getValue().getName());
    }

    @Test
    void create_shouldThrowAndTouchNothingWhenUserIsNotAManager() {

        doThrow(new SocietyAccessDeniedException("You do not have access to this society"))
                .when(societyAccessService).requireActiveManager(USER_ID, SOCIETY_ID);

        assertThrows(SocietyAccessDeniedException.class,
                () -> buildingService.create(USER_ID, SOCIETY_ID, new CreateBuildingRequest("Tower A")));

        // Permission is checked first: no duplicate lookup, no society lookup, no save
        verifyNoInteractions(buildingRepository, societyRepository);
    }

    @Test
    void create_shouldThrowWhenNameAlreadyExistsInSociety() {

        when(buildingRepository.existsBySocietyIdAndName(SOCIETY_ID, "Tower A")).thenReturn(true);

        assertThrows(BuildingNameAlreadyExistsException.class,
                () -> buildingService.create(USER_ID, SOCIETY_ID, new CreateBuildingRequest("Tower A")));

        verify(buildingRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_shouldThrowDuplicateNameWhenDatabaseRejectsRace() {

        when(societyRepository.getReferenceById(SOCIETY_ID)).thenReturn(society());
        when(buildingRepository.saveAndFlush(any(Building.class)))
                .thenThrow(new DataIntegrityViolationException("uq_building_name_per_society"));

        assertThrows(BuildingNameAlreadyExistsException.class,
                () -> buildingService.create(USER_ID, SOCIETY_ID, new CreateBuildingRequest("Tower A")));
    }

    @Test
    void list_shouldReturnBuildingsOfTheSocietyAfterPermissionCheck() {

        Building towerA = new Building(society(), "Tower A");
        Building towerB = new Building(society(), "Tower B");

        when(buildingRepository.findBySocietyIdOrderByNameAsc(SOCIETY_ID))
                .thenReturn(List.of(towerA, towerB));

        List<BuildingResponse> result = buildingService.list(USER_ID, SOCIETY_ID);

        assertEquals(2, result.size());
        assertEquals("Tower A", result.get(0).name());
        assertEquals("Tower B", result.get(1).name());
        verify(societyAccessService).requireActiveManager(USER_ID, SOCIETY_ID);
    }

    @Test
    void list_shouldReturnEmptyListWhenSocietyHasNoBuildings() {

        when(buildingRepository.findBySocietyIdOrderByNameAsc(SOCIETY_ID)).thenReturn(List.of());

        assertTrue(buildingService.list(USER_ID, SOCIETY_ID).isEmpty());
    }

    @Test
    void list_shouldThrowAndNotQueryBuildingsWhenUserIsNotAManager() {

        doThrow(new SocietyAccessDeniedException("You do not have access to this society"))
                .when(societyAccessService).requireActiveManager(USER_ID, SOCIETY_ID);

        assertThrows(SocietyAccessDeniedException.class,
                () -> buildingService.list(USER_ID, SOCIETY_ID));

        verifyNoInteractions(buildingRepository);
    }




}