package com.fixflow.backend.society;

import com.fixflow.backend.exception.PendingRegistrationRequestExistsException;
import com.fixflow.backend.exception.SocietyRegistrationNumberExistsException;
import com.fixflow.backend.platform.PlatformAdmin;
import com.fixflow.backend.society.dto.CreateSocietyRegistrationRequest;
import com.fixflow.backend.society.dto.MySocietyRegistrationRequestResponse;
import com.fixflow.backend.society.dto.SocietyRegistrationRequestResponse;
import com.fixflow.backend.user.User;
import com.fixflow.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SocietyRegistrationRequestServiceTest {

    private static final Long REQUESTER_ID = 1L;

    @Mock
    private SocietyRegistrationRequestRepository requestRepository;

    @Mock
    private SocietyRepository societyRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SocietyRegistrationRequestService requestService;

    private User requester() {
        return new User("Aditya Shahu", "aditya@gmail.com", "hashed-password", "9876543210");
    }

    private CreateSocietyRegistrationRequest validRequest() {
        return new CreateSocietyRegistrationRequest(
                "Green Valley Residency",
                "MH/PUN/2024/1234",
                "Plot 12, Baner Road",
                "Pune",
                "Maharashtra",
                "411045"
        );
    }

    @Test
    void submit_shouldSaveRequestAndReturnPendingResponse() {

        // Arrange
        when(requestRepository.existsByRequestedByIdAndStatus(
                REQUESTER_ID, RegistrationRequestStatus.PENDING)).thenReturn(false);
        when(societyRepository.existsByRegistrationNumberIgnoreCase("MH/PUN/2024/1234"))
                .thenReturn(false);
        when(userRepository.getReferenceById(REQUESTER_ID)).thenReturn(requester());
        when(requestRepository.saveAndFlush(any(SocietyRegistrationRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        SocietyRegistrationRequestResponse response =
                requestService.submit(REQUESTER_ID, validRequest());

        // Assert
        assertNotNull(response);
        assertEquals("Green Valley Residency", response.name());
        assertEquals("MH/PUN/2024/1234", response.registrationNumber());
        assertEquals(RegistrationRequestStatus.PENDING, response.status());

        verify(requestRepository).saveAndFlush(any(SocietyRegistrationRequest.class));
    }

    @Test
    void submit_shouldTrimInputBeforeSaving() {

        // Arrange
        CreateSocietyRegistrationRequest request = new CreateSocietyRegistrationRequest(
                "  Green Valley Residency  ",
                "  MH/PUN/2024/1234  ",
                "  Plot 12, Baner Road  ",
                "  Pune  ",
                "  Maharashtra  ",
                "  411045  "
        );

        when(societyRepository.existsByRegistrationNumberIgnoreCase("MH/PUN/2024/1234"))
                .thenReturn(false);
        when(userRepository.getReferenceById(REQUESTER_ID)).thenReturn(requester());
        when(requestRepository.saveAndFlush(any(SocietyRegistrationRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        requestService.submit(REQUESTER_ID, request);

        // Assert: inspect exactly what was handed to the repository
        ArgumentCaptor<SocietyRegistrationRequest> captor =
                ArgumentCaptor.forClass(SocietyRegistrationRequest.class);
        verify(requestRepository).saveAndFlush(captor.capture());

        SocietyRegistrationRequest saved = captor.getValue();
        assertEquals("Green Valley Residency", saved.getName());
        assertEquals("MH/PUN/2024/1234", saved.getRegistrationNumber());
        assertEquals("Plot 12, Baner Road", saved.getAddress());
        assertEquals("Pune", saved.getCity());
        assertEquals("Maharashtra", saved.getState());
        assertEquals("411045", saved.getPostalCode());
    }

    @Test
    void submit_shouldStoreBlankRegistrationNumberAsNull() {

        // Arrange
        CreateSocietyRegistrationRequest request = new CreateSocietyRegistrationRequest(
                "Green Valley Residency",
                "   ",
                "Plot 12, Baner Road",
                "Pune",
                "Maharashtra",
                "411045"
        );

        when(userRepository.getReferenceById(REQUESTER_ID)).thenReturn(requester());
        when(requestRepository.saveAndFlush(any(SocietyRegistrationRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        SocietyRegistrationRequestResponse response =
                requestService.submit(REQUESTER_ID, request);

        // Assert
        assertNull(response.registrationNumber());

        // No registration number means there is nothing to check against societies
        verifyNoInteractions(societyRepository);
    }

    @Test
    void submit_shouldThrowWhenUserAlreadyHasPendingRequest() {

        // Arrange
        when(requestRepository.existsByRequestedByIdAndStatus(
                REQUESTER_ID, RegistrationRequestStatus.PENDING)).thenReturn(true);

        // Act & Assert
        assertThrows(
                PendingRegistrationRequestExistsException.class,
                () -> requestService.submit(REQUESTER_ID, validRequest())
        );

        // Verify: nothing was saved and the society table was never consulted
        verify(requestRepository, never()).saveAndFlush(any());
        verifyNoInteractions(societyRepository);
    }

    @Test
    void submit_shouldThrowWhenRegistrationNumberBelongsToExistingSociety() {

        // Arrange
        when(societyRepository.existsByRegistrationNumberIgnoreCase("MH/PUN/2024/1234"))
                .thenReturn(true);

        // Act & Assert
        assertThrows(
                SocietyRegistrationNumberExistsException.class,
                () -> requestService.submit(REQUESTER_ID, validRequest())
        );

        // Verify
        verify(requestRepository, never()).saveAndFlush(any());
    }

    @Test
    void submit_shouldThrowPendingExceptionWhenDatabaseRejectsDuplicate() {

        // Arrange: both checks pass, but the unique index fires (the race condition)
        when(userRepository.getReferenceById(REQUESTER_ID)).thenReturn(requester());
        when(requestRepository.saveAndFlush(any(SocietyRegistrationRequest.class)))
                .thenThrow(new DataIntegrityViolationException("uq_srr_one_pending_per_user"));

        // Act & Assert
        assertThrows(
                PendingRegistrationRequestExistsException.class,
                () -> requestService.submit(REQUESTER_ID, validRequest())
        );
    }

    @Test
    void findMine_shouldMapOwnRequestsIncludingRejectionReason() {

        SocietyRegistrationRequest rejected = new SocietyRegistrationRequest(
                requester(), "Green Valley Residency", "MH/PUN/2024/9999",
                "Plot 12, Baner Road", "Pune", "Maharashtra", "411045");
        rejected.reject(
                new PlatformAdmin(new User("Admin", "admin@example.com", "hashed", "9999999999")),
                "Registration number could not be verified");

        when(requestRepository.findByRequestedByIdOrderByCreatedAtDesc(REQUESTER_ID))
                .thenReturn(List.of(rejected));

        List<MySocietyRegistrationRequestResponse> result = requestService.findMine(REQUESTER_ID);

        assertEquals(1, result.size());
        assertEquals(RegistrationRequestStatus.REJECTED, result.get(0).status());
        assertEquals("Registration number could not be verified", result.get(0).rejectionReason());
        assertNull(result.get(0).societyId());
    }

    @Test
    void findMine_shouldReturnEmptyListWhenUserHasNoRequests() {

        when(requestRepository.findByRequestedByIdOrderByCreatedAtDesc(REQUESTER_ID))
                .thenReturn(List.of());

        assertTrue(requestService.findMine(REQUESTER_ID).isEmpty());
    }
}