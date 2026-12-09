package com.fixflow.backend.property;

import com.fixflow.backend.building.Building;
import com.fixflow.backend.building.BuildingRepository;
import com.fixflow.backend.exception.ApartmentFlatNumberAlreadyExistsException;
import com.fixflow.backend.exception.BuildingNotFoundException;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.membership.SocietyAccessService;
import com.fixflow.backend.property.dto.ApartmentResponse;
import com.fixflow.backend.property.dto.CreateApartmentRequest;
import com.fixflow.backend.society.Society;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApartmentServiceTest {

    private static final Long USER_ID = 5L;
    private static final Long SOCIETY_ID = 3L;
    private static final Long BUILDING_ID = 1L;

    @Mock
    private ApartmentRepository apartmentRepository;

    @Mock
    private BuildingRepository buildingRepository;

    @Mock
    private SocietyAccessService societyAccessService;

    @InjectMocks
    private ApartmentService apartmentService;

    private Building building() {
        Society society = new Society("Green Valley", "MH/PUN/2024/1234",
                "Plot 12", "Pune", "Maharashtra", "411045");
        return new Building(society, "Tower A");
    }

    @Test
    void create_shouldTrimFlatNumberAndSaveApartment() {

        when(buildingRepository.findByIdAndSocietyId(BUILDING_ID, SOCIETY_ID))
                .thenReturn(Optional.of(building()));
        when(apartmentRepository.saveAndFlush(any(Apartment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApartmentResponse response = apartmentService.create(
                USER_ID, SOCIETY_ID, BUILDING_ID, new CreateApartmentRequest("  101  ", 1));

        assertEquals("101", response.flatNumber());
        assertEquals(1, response.floorNumber());

        ArgumentCaptor<Apartment> captor = ArgumentCaptor.forClass(Apartment.class);
        verify(apartmentRepository).saveAndFlush(captor.capture());
        assertEquals("101", captor.getValue().getFlatNumber());
    }

    @Test
    void create_shouldAllowMissingFloorNumber() {

        when(buildingRepository.findByIdAndSocietyId(BUILDING_ID, SOCIETY_ID))
                .thenReturn(Optional.of(building()));
        when(apartmentRepository.saveAndFlush(any(Apartment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApartmentResponse response = apartmentService.create(
                USER_ID, SOCIETY_ID, BUILDING_ID, new CreateApartmentRequest("102", null));

        assertNull(response.floorNumber());
    }

    @Test
    void create_shouldThrowAndTouchNothingWhenUserIsNotAManager() {

        doThrow(new SocietyAccessDeniedException("You do not have access to this society"))
                .when(societyAccessService).requireActiveManager(USER_ID, SOCIETY_ID);

        assertThrows(SocietyAccessDeniedException.class,
                () -> apartmentService.create(
                        USER_ID, SOCIETY_ID, BUILDING_ID, new CreateApartmentRequest("101", 1)));

        // Permission is checked first: no building lookup, no apartment work
        verifyNoInteractions(buildingRepository, apartmentRepository);
    }

    @Test
    void create_shouldThrowNotFoundWhenBuildingDoesNotBelongToSociety() {

        when(buildingRepository.findByIdAndSocietyId(BUILDING_ID, SOCIETY_ID))
                .thenReturn(Optional.empty());

        assertThrows(BuildingNotFoundException.class,
                () -> apartmentService.create(
                        USER_ID, SOCIETY_ID, BUILDING_ID, new CreateApartmentRequest("101", 1)));

        verifyNoInteractions(apartmentRepository);
    }

    @Test
    void create_shouldThrowWhenFlatNumberAlreadyExistsInBuilding() {

        when(buildingRepository.findByIdAndSocietyId(BUILDING_ID, SOCIETY_ID))
                .thenReturn(Optional.of(building()));
        when(apartmentRepository.existsByBuildingIdAndFlatNumber(BUILDING_ID, "101"))
                .thenReturn(true);

        assertThrows(ApartmentFlatNumberAlreadyExistsException.class,
                () -> apartmentService.create(
                        USER_ID, SOCIETY_ID, BUILDING_ID, new CreateApartmentRequest("101", 1)));

        verify(apartmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_shouldThrowDuplicateFlatWhenDatabaseRejectsRace() {

        when(buildingRepository.findByIdAndSocietyId(BUILDING_ID, SOCIETY_ID))
                .thenReturn(Optional.of(building()));
        when(apartmentRepository.saveAndFlush(any(Apartment.class)))
                .thenThrow(new DataIntegrityViolationException("uq_apartment_flat_per_building"));

        assertThrows(ApartmentFlatNumberAlreadyExistsException.class,
                () -> apartmentService.create(
                        USER_ID, SOCIETY_ID, BUILDING_ID, new CreateApartmentRequest("101", 1)));
    }

    @Test
    void list_shouldReturnApartmentsOfTheBuildingAfterChecks() {

        Building building = building();

        when(buildingRepository.findByIdAndSocietyId(BUILDING_ID, SOCIETY_ID))
                .thenReturn(Optional.of(building));
        when(apartmentRepository.findByBuildingIdOrderByFlatNumberAsc(BUILDING_ID))
                .thenReturn(List.of(
                        new Apartment(building, "101", 1),
                        new Apartment(building, "102", null)));

        List<ApartmentResponse> result = apartmentService.list(USER_ID, SOCIETY_ID, BUILDING_ID);

        assertEquals(2, result.size());
        assertEquals("101", result.get(0).flatNumber());
        assertNull(result.get(1).floorNumber());
        verify(societyAccessService).requireActiveManager(USER_ID, SOCIETY_ID);
    }

    @Test
    void list_shouldThrowNotFoundAndNotQueryApartmentsWhenBuildingNotInSociety() {

        when(buildingRepository.findByIdAndSocietyId(BUILDING_ID, SOCIETY_ID))
                .thenReturn(Optional.empty());

        assertThrows(BuildingNotFoundException.class,
                () -> apartmentService.list(USER_ID, SOCIETY_ID, BUILDING_ID));

        verifyNoInteractions(apartmentRepository);
    }

    @Test
    void list_shouldThrowAndTouchNothingWhenUserIsNotAManager() {

        doThrow(new SocietyAccessDeniedException("You do not have access to this society"))
                .when(societyAccessService).requireActiveManager(USER_ID, SOCIETY_ID);

        assertThrows(SocietyAccessDeniedException.class,
                () -> apartmentService.list(USER_ID, SOCIETY_ID, BUILDING_ID));

        verifyNoInteractions(buildingRepository, apartmentRepository);
    }
}