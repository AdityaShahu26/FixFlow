package com.fixflow.backend.society;

import com.fixflow.backend.exception.RegistrationRequestAlreadyReviewedException;
import com.fixflow.backend.exception.RegistrationRequestNotFoundException;
import com.fixflow.backend.exception.SocietyRegistrationNumberExistsException;
import com.fixflow.backend.membership.MembershipRole;
import com.fixflow.backend.membership.MembershipStatus;
import com.fixflow.backend.membership.SocietyMembership;
import com.fixflow.backend.membership.SocietyMembershipRepository;
import com.fixflow.backend.platform.PlatformAdmin;
import com.fixflow.backend.platform.PlatformAdminRepository;
import com.fixflow.backend.society.dto.AdminSocietyRegistrationRequestResponse;
import com.fixflow.backend.user.User;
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
class AdminSocietyRegistrationRequestServiceTest {

    @Mock
    private SocietyRepository societyRepository;

    @Mock
    private SocietyMembershipRepository membershipRepository;

    @Mock
    private PlatformAdminRepository platformAdminRepository;

    @Mock
    private SocietyRegistrationRequestRepository requestRepository;

    @InjectMocks
    private AdminSocietyRegistrationRequestService adminService;

    private User requester() {
        return new User("Rahul Sharma", "rahul.fixflow@example.com", "hashed-password", "9876543210");
    }



    @Test
    void approve_shouldCreateSocietyAndManagerMembershipAndMarkApproved() {

        SocietyRegistrationRequest request = pendingRequest();
        PlatformAdmin admin = admin();

        when(requestRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(request));
        when(societyRepository.existsByRegistrationNumberIgnoreCase("MH/PUN/2024/1234"))
                .thenReturn(false);
        when(societyRepository.saveAndFlush(any(Society.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(platformAdminRepository.getReferenceById(10L)).thenReturn(admin);

        AdminSocietyRegistrationRequestResponse response = adminService.approve(1L, 10L);

        assertEquals(RegistrationRequestStatus.APPROVED, response.status());
        assertEquals(RegistrationRequestStatus.APPROVED, request.getStatus());
        assertSame(admin, request.getReviewedBy());
        assertNotNull(request.getReviewedAt());
        assertNotNull(request.getSociety());

        ArgumentCaptor<SocietyMembership> captor = ArgumentCaptor.forClass(SocietyMembership.class);
        verify(membershipRepository).save(captor.capture());

        SocietyMembership membership = captor.getValue();
        assertSame(request.getRequestedBy(), membership.getUser());
        assertSame(request.getSociety(), membership.getSociety());
        assertEquals(MembershipRole.SOCIETY_MANAGER, membership.getRole());
        assertEquals(MembershipStatus.ACTIVE, membership.getStatus());
        assertNotNull(membership.getJoinedAt());
    }

    @Test
    void approve_shouldThrowWhenRequestDoesNotExist() {

        when(requestRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());

        assertThrows(RegistrationRequestNotFoundException.class,
                () -> adminService.approve(999L, 10L));

        verifyNoInteractions(societyRepository, membershipRepository);
    }

    @Test
    void approve_shouldThrowWhenRequestAlreadyReviewed() {

        SocietyRegistrationRequest request = pendingRequest();
        request.reject(admin(), "Incomplete details");

        when(requestRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(request));

        assertThrows(RegistrationRequestAlreadyReviewedException.class,
                () -> adminService.approve(1L, 10L));

        verifyNoInteractions(societyRepository, membershipRepository);
        assertEquals(RegistrationRequestStatus.REJECTED, request.getStatus());
    }

    @Test
    void approve_shouldThrowAndLeaveRequestPendingWhenRegistrationNumberTaken() {

        SocietyRegistrationRequest request = pendingRequest();

        when(requestRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(request));
        when(societyRepository.existsByRegistrationNumberIgnoreCase("MH/PUN/2024/1234"))
                .thenReturn(true);

        assertThrows(SocietyRegistrationNumberExistsException.class,
                () -> adminService.approve(1L, 10L));

        verify(societyRepository, never()).saveAndFlush(any());
        verifyNoInteractions(membershipRepository);
        assertEquals(RegistrationRequestStatus.PENDING, request.getStatus());
    }

    @Test
    void approve_shouldThrowWhenDatabaseRejectsDuplicateRegistrationNumber() {

        SocietyRegistrationRequest request = pendingRequest();

        when(requestRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(request));
        when(societyRepository.existsByRegistrationNumberIgnoreCase("MH/PUN/2024/1234"))
                .thenReturn(false);
        when(societyRepository.saveAndFlush(any(Society.class)))
                .thenThrow(new DataIntegrityViolationException("uq_societies_registration_number"));

        assertThrows(SocietyRegistrationNumberExistsException.class,
                () -> adminService.approve(1L, 10L));

        verifyNoInteractions(membershipRepository);
        assertEquals(RegistrationRequestStatus.PENDING, request.getStatus());
    }

    private SocietyRegistrationRequest pendingRequest() {
        return new SocietyRegistrationRequest(
                requester(),
                "Green Valley Residency",
                "MH/PUN/2024/1234",
                "Plot 12, Baner Road",
                "Pune",
                "Maharashtra",
                "411045"
        );
    }

    private PlatformAdmin admin() {
        return new PlatformAdmin(
                new User("Admin", "rahul@example.com", "hashed-password", "9999999999"));
    }


    @Test
    void listByStatus_shouldMapRequestsIncludingRequesterDetails() {

        User requester = new User(
                "Rahul Sharma", "rahul.fixflow@example.com", "hashed-password", "9876543210");

        SocietyRegistrationRequest request = new SocietyRegistrationRequest(
                requester,
                "Green Valley Residency",
                "MH/PUN/2024/1234",
                "Plot 12, Baner Road",
                "Pune",
                "Maharashtra",
                "411045"
        );

        when(requestRepository.findByStatusOrderByCreatedAtAsc(RegistrationRequestStatus.PENDING))
                .thenReturn(List.of(request));

        List<AdminSocietyRegistrationRequestResponse> result =
                adminService.listByStatus(RegistrationRequestStatus.PENDING);

        assertEquals(1, result.size());
        assertEquals("Green Valley Residency", result.get(0).name());
        assertEquals(RegistrationRequestStatus.PENDING, result.get(0).status());
        assertEquals("rahul.fixflow@example.com", result.get(0).requester().email());
        assertEquals("Rahul Sharma", result.get(0).requester().fullName());
    }

    @Test
    void listByStatus_shouldReturnEmptyListWhenNothingMatches() {

        when(requestRepository.findByStatusOrderByCreatedAtAsc(RegistrationRequestStatus.APPROVED))
                .thenReturn(List.of());

        List<AdminSocietyRegistrationRequestResponse> result =
                adminService.listByStatus(RegistrationRequestStatus.APPROVED);

        assertTrue(result.isEmpty());
        verify(requestRepository).findByStatusOrderByCreatedAtAsc(RegistrationRequestStatus.APPROVED);
    }

    @Test
    void reject_shouldMarkRequestRejectedWithoutCreatingSocietyOrMembership() {

        SocietyRegistrationRequest request = pendingRequest();
        PlatformAdmin admin = admin();

        when(requestRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(request));
        when(platformAdminRepository.getReferenceById(10L)).thenReturn(admin);

        AdminSocietyRegistrationRequestResponse response =
                adminService.reject(1L, 10L, "  Could not verify the number  ");

        assertEquals(RegistrationRequestStatus.REJECTED, response.status());
        assertEquals("Could not verify the number", response.rejectionReason());
        assertSame(admin, request.getReviewedBy());
        assertNotNull(request.getReviewedAt());
        assertNull(request.getSociety());

        verifyNoInteractions(societyRepository, membershipRepository);
    }

    @Test
    void reject_shouldThrowWhenRequestDoesNotExist() {

        when(requestRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());

        assertThrows(RegistrationRequestNotFoundException.class,
                () -> adminService.reject(999L, 10L, "Not valid"));
    }

    @Test
    void reject_shouldThrowWhenRequestAlreadyReviewed() {

        SocietyRegistrationRequest request = pendingRequest();
        request.reject(admin(), "First decision");

        when(requestRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(request));

        assertThrows(RegistrationRequestAlreadyReviewedException.class,
                () -> adminService.reject(1L, 10L, "Second decision"));

        assertEquals("First decision", request.getRejectionReason());
    }


}