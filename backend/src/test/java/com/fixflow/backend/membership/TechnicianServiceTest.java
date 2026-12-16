package com.fixflow.backend.membership;

import com.fixflow.backend.exception.MembershipAlreadyExistsException;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.exception.UserNotFoundException;
import com.fixflow.backend.membership.dto.MemberResponse;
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

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TechnicianServiceTest {

    private static final Long MANAGER_ID = 5L;
    private static final Long SOCIETY_ID = 3L;

    @Mock
    private SocietyMembershipRepository membershipRepository;

    @Mock
    private SocietyRepository societyRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SocietyAccessService societyAccessService;

    @InjectMocks
    private TechnicianService technicianService;

    private final Society society =
            new Society("Green Valley", null, "Plot 12", "Pune", "Maharashtra", "411045");

    private User user() {
        return new User("Meera Joshi", "user08@fixflow.test", "hashed-password", "9876543208");
    }

    @Test
    void add_shouldCreateActiveTechnicianMembershipWithNormalizedEmail() {

        when(userRepository.findByEmailIgnoreCase("user08@fixflow.test"))
                .thenReturn(Optional.of(user()));
        when(societyRepository.getReferenceById(SOCIETY_ID)).thenReturn(society);
        when(membershipRepository.saveAndFlush(any(SocietyMembership.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MemberResponse response =
                technicianService.add(MANAGER_ID, SOCIETY_ID, "  User08@FixFlow.test  ");

        assertEquals(MembershipRole.TECHNICIAN, response.role());
        assertEquals(MembershipStatus.ACTIVE, response.status());
        assertNotNull(response.joinedAt());

        ArgumentCaptor<SocietyMembership> captor = ArgumentCaptor.forClass(SocietyMembership.class);
        verify(membershipRepository).saveAndFlush(captor.capture());
        assertEquals(MembershipRole.TECHNICIAN, captor.getValue().getRole());
        verify(societyAccessService).requireActiveManager(MANAGER_ID, SOCIETY_ID);
    }

    @Test
    void add_shouldThrowNotFoundWhenEmailIsNotRegistered() {

        when(userRepository.findByEmailIgnoreCase("nobody@nowhere.test"))
                .thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> technicianService.add(MANAGER_ID, SOCIETY_ID, "nobody@nowhere.test"));

        verifyNoInteractions(membershipRepository, societyRepository);
    }

    @Test
    void add_shouldThrowConflictWhenUserAlreadyHasMembershipInSociety() {

        when(userRepository.findByEmailIgnoreCase("user08@fixflow.test"))
                .thenReturn(Optional.of(user()));
        when(membershipRepository.findByUserIdAndSocietyId(any(), eq(SOCIETY_ID)))
                .thenReturn(Optional.of(new SocietyMembership(
                        user(), society, MembershipRole.RESIDENT, MembershipStatus.ACTIVE)));

        assertThrows(MembershipAlreadyExistsException.class,
                () -> technicianService.add(MANAGER_ID, SOCIETY_ID, "user08@fixflow.test"));

        verify(membershipRepository, never()).saveAndFlush(any());
    }

    @Test
    void add_shouldThrowConflictWhenDatabaseRejectsDuplicateMembership() {

        when(userRepository.findByEmailIgnoreCase("user08@fixflow.test"))
                .thenReturn(Optional.of(user()));
        when(societyRepository.getReferenceById(SOCIETY_ID)).thenReturn(society);
        when(membershipRepository.saveAndFlush(any(SocietyMembership.class)))
                .thenThrow(new DataIntegrityViolationException("uq_memberships_user_society"));

        assertThrows(MembershipAlreadyExistsException.class,
                () -> technicianService.add(MANAGER_ID, SOCIETY_ID, "user08@fixflow.test"));
    }

    @Test
    void add_shouldThrowAndTouchNothingWhenUserIsNotAManager() {

        doThrow(new SocietyAccessDeniedException("You do not have access to this society"))
                .when(societyAccessService).requireActiveManager(MANAGER_ID, SOCIETY_ID);

        assertThrows(SocietyAccessDeniedException.class,
                () -> technicianService.add(MANAGER_ID, SOCIETY_ID, "user08@fixflow.test"));

        verifyNoInteractions(userRepository, membershipRepository, societyRepository);
    }
}