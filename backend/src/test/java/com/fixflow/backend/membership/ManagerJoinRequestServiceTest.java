package com.fixflow.backend.membership;

import com.fixflow.backend.building.Building;
import com.fixflow.backend.exception.JoinRequestAlreadyDecidedException;
import com.fixflow.backend.exception.JoinRequestNotFoundException;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.membership.dto.JoinRequestDecisionResponse;
import com.fixflow.backend.membership.dto.ManagerJoinRequestResponse;
import com.fixflow.backend.property.Apartment;
import com.fixflow.backend.property.ApartmentRelationship;
import com.fixflow.backend.property.MembershipApartment;
import com.fixflow.backend.property.MembershipApartmentRepository;
import com.fixflow.backend.society.Society;
import com.fixflow.backend.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ManagerJoinRequestServiceTest {

    private static final Long MANAGER_ID = 5L;
    private static final Long SOCIETY_ID = 3L;

    @Mock
    private MembershipApartmentRepository membershipApartmentRepository;

    @Mock
    private SocietyAccessService societyAccessService;

    @InjectMocks
    private ManagerJoinRequestService managerJoinRequestService;

    @Mock
    private SocietyMembershipRepository membershipRepository;

    private SocietyMembership membershipWith(MembershipRole role, MembershipStatus status) {
        Society society = new Society("Green Valley", null, "Plot 12", "Pune", "Maharashtra", "411045");
        User user = new User("Test Resident", "resident@test.com", "hashed-password", "9876543210");
        return new SocietyMembership(user, society, role, status);
    }

    @Test
    void approve_shouldActivateMembershipAndSetJoinDate() {

        SocietyMembership membership = membershipWith(MembershipRole.RESIDENT, MembershipStatus.PENDING);
        when(membershipRepository.findByIdAndSocietyIdForUpdate(9L, SOCIETY_ID))
                .thenReturn(Optional.of(membership));

        JoinRequestDecisionResponse response =
                managerJoinRequestService.approve(MANAGER_ID, SOCIETY_ID, 9L);

        assertEquals(MembershipStatus.ACTIVE, response.status());
        assertEquals(MembershipStatus.ACTIVE, membership.getStatus());
        assertNotNull(membership.getJoinedAt());
        assertNull(membership.getRejectionReason());
    }

    @Test
    void reject_shouldStoreTrimmedReason() {

        SocietyMembership membership = membershipWith(MembershipRole.RESIDENT, MembershipStatus.PENDING);
        when(membershipRepository.findByIdAndSocietyIdForUpdate(9L, SOCIETY_ID))
                .thenReturn(Optional.of(membership));

        JoinRequestDecisionResponse response = managerJoinRequestService.reject(
                MANAGER_ID, SOCIETY_ID, 9L, "  We could not verify your flat  ");

        assertEquals(MembershipStatus.REJECTED, response.status());
        assertEquals("We could not verify your flat", membership.getRejectionReason());
        assertNull(membership.getJoinedAt());
    }

    @Test
    void approve_shouldThrowNotFoundWhenMembershipIsNotInThisSociety() {

        when(membershipRepository.findByIdAndSocietyIdForUpdate(999L, SOCIETY_ID))
                .thenReturn(Optional.empty());

        assertThrows(JoinRequestNotFoundException.class,
                () -> managerJoinRequestService.approve(MANAGER_ID, SOCIETY_ID, 999L));
    }

    @Test
    void approve_shouldThrowSameNotFoundForAManagersOwnMembership() {

        SocietyMembership manager = membershipWith(MembershipRole.SOCIETY_MANAGER, MembershipStatus.ACTIVE);
        when(membershipRepository.findByIdAndSocietyIdForUpdate(2L, SOCIETY_ID))
                .thenReturn(Optional.of(manager));

        JoinRequestNotFoundException exception = assertThrows(JoinRequestNotFoundException.class,
                () -> managerJoinRequestService.approve(MANAGER_ID, SOCIETY_ID, 2L));

        assertEquals("Join request not found", exception.getMessage());
        assertEquals(MembershipStatus.ACTIVE, manager.getStatus());
    }

    @Test
    void approve_shouldThrowConflictWhenAlreadyDecided() {

        SocietyMembership active = membershipWith(MembershipRole.RESIDENT, MembershipStatus.ACTIVE);
        when(membershipRepository.findByIdAndSocietyIdForUpdate(9L, SOCIETY_ID))
                .thenReturn(Optional.of(active));

        assertThrows(JoinRequestAlreadyDecidedException.class,
                () -> managerJoinRequestService.approve(MANAGER_ID, SOCIETY_ID, 9L));
    }

    @Test
    void reject_shouldNotTouchAnAlreadyActiveMember() {

        SocietyMembership active = membershipWith(MembershipRole.RESIDENT, MembershipStatus.ACTIVE);
        when(membershipRepository.findByIdAndSocietyIdForUpdate(9L, SOCIETY_ID))
                .thenReturn(Optional.of(active));

        assertThrows(JoinRequestAlreadyDecidedException.class,
                () -> managerJoinRequestService.reject(MANAGER_ID, SOCIETY_ID, 9L, "Changed my mind"));

        assertEquals(MembershipStatus.ACTIVE, active.getStatus());
        assertNull(active.getRejectionReason());
    }

    @Test
    void approve_shouldThrowAndTouchNothingWhenUserIsNotAManager() {

        doThrow(new SocietyAccessDeniedException("You do not have access to this society"))
                .when(societyAccessService).requireActiveManager(MANAGER_ID, SOCIETY_ID);

        assertThrows(SocietyAccessDeniedException.class,
                () -> managerJoinRequestService.approve(MANAGER_ID, SOCIETY_ID, 9L));

        verifyNoInteractions(membershipRepository);
    }

    @Test
    void list_shouldMapApplicantAndFlatDetailsAfterPermissionCheck() {

        Society society = new Society("Green Valley", null, "Plot 12", "Pune", "Maharashtra", "411045");
        User applicant = new User("Test Resident", "resident@test.com", "hashed-password", "9876543210");
        SocietyMembership membership = new SocietyMembership(
                applicant, society, MembershipRole.RESIDENT, MembershipStatus.PENDING);
        Apartment apartment = new Apartment(new Building(society, "Tower A"), "101", 1);

        when(membershipApartmentRepository.findOpenLinks(
                SOCIETY_ID, MembershipRole.RESIDENT, MembershipStatus.PENDING))
                .thenReturn(List.of(new MembershipApartment(
                        membership, apartment, ApartmentRelationship.TENANT, Instant.now())));

        List<ManagerJoinRequestResponse> result = managerJoinRequestService.list(
                MANAGER_ID, SOCIETY_ID, MembershipStatus.PENDING);

        assertEquals(1, result.size());
        assertEquals("Test Resident", result.get(0).applicant().fullName());
        assertEquals("resident@test.com", result.get(0).applicant().email());
        assertEquals("Tower A", result.get(0).buildingName());
        assertEquals("101", result.get(0).flatNumber());
        assertEquals(ApartmentRelationship.TENANT, result.get(0).relationship());
        verify(societyAccessService).requireActiveManager(MANAGER_ID, SOCIETY_ID);
    }

    @Test
    void list_shouldReturnEmptyListWhenNothingMatches() {

        when(membershipApartmentRepository.findOpenLinks(
                SOCIETY_ID, MembershipRole.RESIDENT, MembershipStatus.PENDING))
                .thenReturn(List.of());

        assertTrue(managerJoinRequestService
                .list(MANAGER_ID, SOCIETY_ID, MembershipStatus.PENDING).isEmpty());
    }

    @Test
    void list_shouldThrowAndNotQueryWhenUserIsNotAManager() {

        doThrow(new SocietyAccessDeniedException("You do not have access to this society"))
                .when(societyAccessService).requireActiveManager(MANAGER_ID, SOCIETY_ID);

        assertThrows(SocietyAccessDeniedException.class, () -> managerJoinRequestService
                .list(MANAGER_ID, SOCIETY_ID, MembershipStatus.PENDING));

        verifyNoInteractions(membershipApartmentRepository);
    }
}