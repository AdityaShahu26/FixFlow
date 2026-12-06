package com.fixflow.backend.membership;

import com.fixflow.backend.exception.SocietyAccessDeniedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
}