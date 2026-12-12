package com.fixflow.backend.membership;

import com.fixflow.backend.building.Building;
import com.fixflow.backend.building.BuildingRepository;
import com.fixflow.backend.exception.ApartmentNotFoundException;
import com.fixflow.backend.exception.MembershipAlreadyExistsException;
import com.fixflow.backend.exception.SocietyNotFoundException;
import com.fixflow.backend.membership.dto.CreateJoinRequest;
import com.fixflow.backend.membership.dto.JoinRequestResponse;
import com.fixflow.backend.property.Apartment;
import com.fixflow.backend.property.ApartmentRelationship;
import com.fixflow.backend.property.ApartmentRepository;
import com.fixflow.backend.property.MembershipApartment;
import com.fixflow.backend.property.MembershipApartmentRepository;
import com.fixflow.backend.society.Society;
import com.fixflow.backend.society.SocietyRepository;
import com.fixflow.backend.user.User;
import com.fixflow.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JoinRequestServiceTest {

    private static final Long USER_ID = 7L;
    private static final Long SOCIETY_ID = 3L;

    @Mock
    private SocietyRepository societyRepository;

    @Mock
    private BuildingRepository buildingRepository;

    @Mock
    private ApartmentRepository apartmentRepository;

    @Mock
    private SocietyMembershipRepository membershipRepository;

    @Mock
    private MembershipApartmentRepository membershipApartmentRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private JoinRequestService joinRequestService;

    private final Society society = new Society("Green Valley", "MH/PUN/2024/1234",
            "Plot 12", "Pune", "Maharashtra", "411045");
    private final Building building = new Building(society, "Tower A");
    private final Apartment apartment = new Apartment(building, "101", 1);

    private User user() {
        return new User("Test Resident", "resident@test.com", "hashed-password", "9876543210");
    }

    private CreateJoinRequest request() {
        return new CreateJoinRequest("Tower A", "101", ApartmentRelationship.TENANT);
    }

    private void stubSocietyAndFlatFound() {
        when(societyRepository.findById(SOCIETY_ID)).thenReturn(Optional.of(society));
        when(buildingRepository.findBySocietyIdAndName(SOCIETY_ID, "Tower A"))
                .thenReturn(Optional.of(building));
        when(apartmentRepository.findByBuildingIdAndFlatNumber(any(), eq("101")))
                .thenReturn(Optional.of(apartment));
    }

    @Test
    void create_shouldCreatePendingResidentMembershipAndLinkForNewUser() {

        stubSocietyAndFlatFound();
        when(membershipRepository.findByUserIdAndSocietyId(USER_ID, SOCIETY_ID))
                .thenReturn(Optional.empty());
        when(userRepository.getReferenceById(USER_ID)).thenReturn(user());
        when(membershipRepository.saveAndFlush(any(SocietyMembership.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(membershipApartmentRepository.saveAndFlush(any(MembershipApartment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        JoinRequestResponse response = joinRequestService.create(USER_ID, SOCIETY_ID, request());

        assertEquals(MembershipStatus.PENDING, response.status());
        assertEquals("Tower A", response.buildingName());
        assertEquals("101", response.flatNumber());
        assertEquals(ApartmentRelationship.TENANT, response.relationship());

        ArgumentCaptor<SocietyMembership> membershipCaptor =
                ArgumentCaptor.forClass(SocietyMembership.class);
        verify(membershipRepository).saveAndFlush(membershipCaptor.capture());
        assertEquals(MembershipRole.RESIDENT, membershipCaptor.getValue().getRole());
        assertEquals(MembershipStatus.PENDING, membershipCaptor.getValue().getStatus());
        assertNull(membershipCaptor.getValue().getJoinedAt());

        ArgumentCaptor<MembershipApartment> linkCaptor =
                ArgumentCaptor.forClass(MembershipApartment.class);
        verify(membershipApartmentRepository).saveAndFlush(linkCaptor.capture());
        assertEquals(ApartmentRelationship.TENANT, linkCaptor.getValue().getRelationship());
        assertNull(linkCaptor.getValue().getValidUntil());
    }

    @Test
    void create_shouldThrowNotFoundWhenSocietyDoesNotExist() {

        when(societyRepository.findById(SOCIETY_ID)).thenReturn(Optional.empty());

        assertThrows(SocietyNotFoundException.class,
                () -> joinRequestService.create(USER_ID, SOCIETY_ID, request()));

        verifyNoInteractions(buildingRepository, apartmentRepository,
                membershipRepository, membershipApartmentRepository);
    }

    @Test
    void create_shouldThrowApartmentNotFoundWhenBuildingDoesNotExistInSociety() {

        when(societyRepository.findById(SOCIETY_ID)).thenReturn(Optional.of(society));
        when(buildingRepository.findBySocietyIdAndName(SOCIETY_ID, "Tower A"))
                .thenReturn(Optional.empty());

        assertThrows(ApartmentNotFoundException.class,
                () -> joinRequestService.create(USER_ID, SOCIETY_ID, request()));

        verifyNoInteractions(apartmentRepository, membershipRepository, membershipApartmentRepository);
    }

    @Test
    void create_shouldThrowSameApartmentNotFoundWhenFlatDoesNotExist() {

        when(societyRepository.findById(SOCIETY_ID)).thenReturn(Optional.of(society));
        when(buildingRepository.findBySocietyIdAndName(SOCIETY_ID, "Tower A"))
                .thenReturn(Optional.of(building));
        when(apartmentRepository.findByBuildingIdAndFlatNumber(any(), eq("101")))
                .thenReturn(Optional.empty());

        ApartmentNotFoundException exception = assertThrows(ApartmentNotFoundException.class,
                () -> joinRequestService.create(USER_ID, SOCIETY_ID, request()));

        assertEquals("Apartment not found", exception.getMessage());
        verifyNoInteractions(membershipRepository, membershipApartmentRepository);
    }

    @Test
    void create_shouldThrowConflictWhenMembershipIsAlreadyActive() {

        stubSocietyAndFlatFound();
        when(membershipRepository.findByUserIdAndSocietyId(USER_ID, SOCIETY_ID))
                .thenReturn(Optional.of(new SocietyMembership(
                        user(), society, MembershipRole.RESIDENT, MembershipStatus.ACTIVE)));

        assertThrows(MembershipAlreadyExistsException.class,
                () -> joinRequestService.create(USER_ID, SOCIETY_ID, request()));

        verifyNoInteractions(membershipApartmentRepository);
        verify(membershipRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_shouldTellSuspendedUserToContactTheManager() {

        stubSocietyAndFlatFound();
        when(membershipRepository.findByUserIdAndSocietyId(USER_ID, SOCIETY_ID))
                .thenReturn(Optional.of(new SocietyMembership(
                        user(), society, MembershipRole.RESIDENT, MembershipStatus.SUSPENDED)));

        MembershipAlreadyExistsException exception = assertThrows(
                MembershipAlreadyExistsException.class,
                () -> joinRequestService.create(USER_ID, SOCIETY_ID, request()));

        assertTrue(exception.getMessage().contains("suspended"));
        verifyNoInteractions(membershipApartmentRepository);
    }

    @Test
    void create_shouldReopenRejectedMembershipAndCloseOldLinks() {

        stubSocietyAndFlatFound();

        SocietyMembership rejected = new SocietyMembership(
                user(), society, MembershipRole.RESIDENT, MembershipStatus.REJECTED);
        MembershipApartment oldLink = new MembershipApartment(
                rejected, apartment, ApartmentRelationship.OWNER,
                Instant.parse("2026-12-01T00:00:00Z"));

        when(membershipRepository.findByUserIdAndSocietyId(USER_ID, SOCIETY_ID))
                .thenReturn(Optional.of(rejected));
        when(membershipApartmentRepository.findByMembershipIdAndValidUntilIsNull(any()))
                .thenReturn(List.of(oldLink));
        when(membershipRepository.saveAndFlush(any(SocietyMembership.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(membershipApartmentRepository.saveAndFlush(any(MembershipApartment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        JoinRequestResponse response = joinRequestService.create(USER_ID, SOCIETY_ID, request());

        // Same row reused, back to PENDING
        assertSame(MembershipStatus.PENDING, rejected.getStatus());
        assertEquals(MembershipStatus.PENDING, response.status());

        // The old link was ended, and a new one was added
        assertNotNull(oldLink.getValidUntil());
        verify(membershipApartmentRepository).saveAllAndFlush(any());
        verify(membershipApartmentRepository).saveAndFlush(any(MembershipApartment.class));

        // No second membership row was created
        verify(membershipRepository, never()).saveAndFlush(argThat(m -> m != rejected));
    }

    @Test
    void create_shouldThrowConflictWhenDatabaseRejectsDuplicateMembership() {

        stubSocietyAndFlatFound();
        when(membershipRepository.findByUserIdAndSocietyId(USER_ID, SOCIETY_ID))
                .thenReturn(Optional.empty());
        when(userRepository.getReferenceById(USER_ID)).thenReturn(user());
        when(membershipRepository.saveAndFlush(any(SocietyMembership.class)))
                .thenThrow(new DataIntegrityViolationException("uq_memberships_user_society"));

        assertThrows(MembershipAlreadyExistsException.class,
                () -> joinRequestService.create(USER_ID, SOCIETY_ID, request()));

        verifyNoInteractions(membershipApartmentRepository);
    }
}