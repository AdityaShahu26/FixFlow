package com.fixflow.backend.membership;

import com.fixflow.backend.building.Building;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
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