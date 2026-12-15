package com.fixflow.backend.membership;

import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.membership.dto.MemberResponse;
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
class SocietyMemberServiceTest {

    private static final Long MANAGER_ID = 5L;
    private static final Long SOCIETY_ID = 3L;

    @Mock
    private SocietyMembershipRepository membershipRepository;

    @Mock
    private SocietyAccessService societyAccessService;

    @InjectMocks
    private SocietyMemberService societyMemberService;

    @Test
    void list_shouldMapMemberDetailsAfterPermissionCheck() {

        Society society = new Society("Green Valley", null, "Plot 12", "Pune", "Maharashtra", "411045");
        User user = new User("Test Resident", "resident@test.com", "hashed-password", "9876543210");
        SocietyMembership membership = new SocietyMembership(
                user, society, MembershipRole.RESIDENT, MembershipStatus.ACTIVE);
        membership.setJoinedAt(Instant.parse("2026-12-14T08:09:17Z"));

        when(membershipRepository.findBySocietyIdOrderByUserFullNameAsc(SOCIETY_ID))
                .thenReturn(List.of(membership));

        List<MemberResponse> result = societyMemberService.list(MANAGER_ID, SOCIETY_ID);

        assertEquals(1, result.size());
        assertEquals("Test Resident", result.get(0).fullName());
        assertEquals("resident@test.com", result.get(0).email());
        assertEquals(MembershipRole.RESIDENT, result.get(0).role());
        assertEquals(MembershipStatus.ACTIVE, result.get(0).status());
        assertNotNull(result.get(0).joinedAt());
        verify(societyAccessService).requireActiveManager(MANAGER_ID, SOCIETY_ID);
    }

    @Test
    void list_shouldReturnEmptyListWhenSocietyHasNoMembers() {

        when(membershipRepository.findBySocietyIdOrderByUserFullNameAsc(SOCIETY_ID))
                .thenReturn(List.of());

        assertTrue(societyMemberService.list(MANAGER_ID, SOCIETY_ID).isEmpty());
    }

    @Test
    void list_shouldThrowAndNotQueryWhenUserIsNotAManager() {

        doThrow(new SocietyAccessDeniedException("You do not have access to this society"))
                .when(societyAccessService).requireActiveManager(MANAGER_ID, SOCIETY_ID);

        assertThrows(SocietyAccessDeniedException.class,
                () -> societyMemberService.list(MANAGER_ID, SOCIETY_ID));

        verifyNoInteractions(membershipRepository);
    }
}