package com.fixflow.backend.membership;

import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.society.Society;
import com.fixflow.backend.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SocietyAccessServiceTest {

    @Mock
    private SocietyMembershipRepository membershipRepository;

    @InjectMocks
    private SocietyAccessService societyAccessService;

    @Test
    void requireActiveManager_shouldPassForActiveManagerOfThatSociety() {

        when(membershipRepository.existsByUserIdAndSocietyIdAndRoleAndStatus(
                2L, 1L, MembershipRole.SOCIETY_MANAGER, MembershipStatus.ACTIVE))
                .thenReturn(true);

        assertDoesNotThrow(() -> societyAccessService.requireActiveManager(2L, 1L));
    }

    @Test
    void requireActiveManager_shouldThrowWhenUserIsNotAnActiveManager() {

        when(membershipRepository.existsByUserIdAndSocietyIdAndRoleAndStatus(
                3L, 1L, MembershipRole.SOCIETY_MANAGER, MembershipStatus.ACTIVE))
                .thenReturn(false);

        assertThrows(SocietyAccessDeniedException.class,
                () -> societyAccessService.requireActiveManager(3L, 1L));
    }

    @Test
    void requireActiveMember_shouldReturnTheMembershipOfAnActiveMember() {

        SocietyMembership membership = new SocietyMembership(
                new User("Test User", "test@example.com", "hashed", "9876543210"),
                new Society("Green Valley", null, "Plot 12", "Pune", "Maharashtra", "411045"),
                MembershipRole.RESIDENT, MembershipStatus.ACTIVE);

        when(membershipRepository.findByUserIdAndSocietyIdAndStatus(
                7L, 3L, MembershipStatus.ACTIVE)).thenReturn(Optional.of(membership));

        assertSame(membership, societyAccessService.requireActiveMember(7L, 3L));
    }

    @Test
    void requireActiveMember_shouldThrowWhenThereIsNoActiveMembership() {

        when(membershipRepository.findByUserIdAndSocietyIdAndStatus(
                9L, 3L, MembershipStatus.ACTIVE)).thenReturn(Optional.empty());

        assertThrows(SocietyAccessDeniedException.class,
                () -> societyAccessService.requireActiveMember(9L, 3L));
    }
}