package com.fixflow.backend.property;

import com.fixflow.backend.building.Building;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.membership.MembershipRole;
import com.fixflow.backend.membership.MembershipStatus;
import com.fixflow.backend.membership.SocietyAccessService;
import com.fixflow.backend.membership.SocietyMembership;
import com.fixflow.backend.property.dto.MyApartmentResponse;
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
class MyApartmentServiceTest {

    private static final Long USER_ID = 7L;
    private static final Long SOCIETY_ID = 3L;

    @Mock
    private MembershipApartmentRepository membershipApartmentRepository;

    @Mock
    private SocietyAccessService societyAccessService;

    @InjectMocks
    private MyApartmentService myApartmentService;

    @Test
    void list_shouldUseTheMembershipReturnedByTheAccessCheck() {

        Society society = new Society("Green Valley", null, "Plot 12", "Pune", "Maharashtra", "411045");
        User user = new User("Test Resident", "resident@test.com", "hashed-password", "9876543210");

        SocietyMembership membership = mock(SocietyMembership.class);
        when(membership.getId()).thenReturn(4L);
        when(societyAccessService.requireActiveMember(USER_ID, SOCIETY_ID)).thenReturn(membership);

        SocietyMembership realMembership = new SocietyMembership(
                user, society, MembershipRole.RESIDENT, MembershipStatus.ACTIVE);
        Apartment apartment = new Apartment(new Building(society, "Tower A"), "101", 1);

        when(membershipApartmentRepository.findOpenLinksWithApartment(4L))
                .thenReturn(List.of(new MembershipApartment(
                        realMembership, apartment, ApartmentRelationship.TENANT, Instant.now())));

        List<MyApartmentResponse> result = myApartmentService.list(USER_ID, SOCIETY_ID);

        assertEquals(1, result.size());
        assertEquals("Tower A", result.get(0).buildingName());
        assertEquals("101", result.get(0).flatNumber());
        assertEquals(ApartmentRelationship.TENANT, result.get(0).relationship());

        // Repository ko wahi membership ID mili jo access check ne di thi, client ki nahi
        verify(membershipApartmentRepository).findOpenLinksWithApartment(4L);
    }

    @Test
    void list_shouldReturnEmptyListForMemberWithoutAFlat() {

        SocietyMembership manager = mock(SocietyMembership.class);
        when(manager.getId()).thenReturn(3L);
        when(societyAccessService.requireActiveMember(USER_ID, SOCIETY_ID)).thenReturn(manager);
        when(membershipApartmentRepository.findOpenLinksWithApartment(3L)).thenReturn(List.of());

        assertTrue(myApartmentService.list(USER_ID, SOCIETY_ID).isEmpty());
    }

    @Test
    void list_shouldThrowAndNotQueryWhenUserIsNotAnActiveMember() {

        when(societyAccessService.requireActiveMember(USER_ID, SOCIETY_ID))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        assertThrows(SocietyAccessDeniedException.class,
                () -> myApartmentService.list(USER_ID, SOCIETY_ID));

        verifyNoInteractions(membershipApartmentRepository);
    }
}