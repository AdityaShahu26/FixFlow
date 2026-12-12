package com.fixflow.backend.membership;

import com.fixflow.backend.membership.dto.MySocietyMembershipResponse;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MembershipServiceTest {

    private static final Long USER_ID = 5L;

    @Mock
    private SocietyMembershipRepository membershipRepository;

    @InjectMocks
    private MembershipService membershipService;

    private Society society(String name) {
        return new Society(name, null, "Plot 12", "Pune", "Maharashtra", "411045");
    }

    private User user() {
        return new User("Test User", "test@example.com", "hashed-password", "9876543210");
    }

    @Test
    void findMySocieties_shouldMapEveryStatusIncludingPendingWithNoJoinDate() {

        SocietyMembership active = new SocietyMembership(
                user(), society("Green Valley"), MembershipRole.SOCIETY_MANAGER, MembershipStatus.ACTIVE);
        active.setJoinedAt(Instant.parse("2026-12-03T11:14:27Z"));

        SocietyMembership pending = new SocietyMembership(
                user(), society("Lake View"), MembershipRole.RESIDENT, MembershipStatus.PENDING);

        when(membershipRepository.findByUserIdOrderBySocietyNameAsc(USER_ID))
                .thenReturn(List.of(active, pending));

        List<MySocietyMembershipResponse> result = membershipService.findMySocieties(USER_ID);

        assertEquals(2, result.size());

        assertEquals("Green Valley", result.get(0).societyName());
        assertEquals(MembershipRole.SOCIETY_MANAGER, result.get(0).role());
        assertEquals(MembershipStatus.ACTIVE, result.get(0).status());
        assertNotNull(result.get(0).joinedAt());

        assertEquals("Lake View", result.get(1).societyName());
        assertEquals(MembershipStatus.PENDING, result.get(1).status());
        assertNull(result.get(1).joinedAt());
    }

    @Test
    void findMySocieties_shouldReturnEmptyListWhenUserHasNoMemberships() {

        when(membershipRepository.findByUserIdOrderBySocietyNameAsc(USER_ID))
                .thenReturn(List.of());

        assertTrue(membershipService.findMySocieties(USER_ID).isEmpty());
    }
    @Test
    void findMySocieties_shouldShowRejectionReasonOnRejectedMembership() {

        SocietyMembership rejected = new SocietyMembership(
                user(), society("Lake View"), MembershipRole.RESIDENT, MembershipStatus.REJECTED);
        rejected.setRejectionReason("We could not verify your flat");

        when(membershipRepository.findByUserIdOrderBySocietyNameAsc(USER_ID))
                .thenReturn(List.of(rejected));

        List<MySocietyMembershipResponse> result = membershipService.findMySocieties(USER_ID);

        assertEquals(MembershipStatus.REJECTED, result.get(0).status());
        assertEquals("We could not verify your flat", result.get(0).rejectionReason());
    }
}