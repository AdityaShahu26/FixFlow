package com.fixflow.backend.membership;

import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.membership.dto.ManagerJoinRequestResponse;
import com.fixflow.backend.property.ApartmentRelationship;
import com.fixflow.backend.user.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ManagerJoinRequestController.class)
@Import(SecurityConfig.class)
class ManagerJoinRequestControllerTest {

    private static final String URL = "/api/v1/societies/3/join-requests";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ManagerJoinRequestService managerJoinRequestService;

    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    private RequestPostProcessor loggedInUser() {
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        when(userDetails.getUserId()).thenReturn(5L);

        return authentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, List.of()));
    }

    private ManagerJoinRequestResponse sample() {
        return new ManagerJoinRequestResponse(
                9L,
                new ManagerJoinRequestResponse.Applicant(
                        "Test Resident", "resident@test.com", "9876543210"),
                "Tower A", "101", ApartmentRelationship.TENANT,
                MembershipStatus.PENDING, Instant.parse("2026-12-12T07:00:00Z"), null);
    }

    @Test
    void shouldListPendingRequestsByDefaultUsingSessionUserAndUrlSociety() throws Exception {

        when(managerJoinRequestService.list(5L, 3L, MembershipStatus.PENDING))
                .thenReturn(List.of(sample()));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].membershipId").value(9))
                .andExpect(jsonPath("$[0].applicant.email").value("resident@test.com"))
                .andExpect(jsonPath("$[0].flatNumber").value("101"));

        verify(managerJoinRequestService).list(5L, 3L, MembershipStatus.PENDING);
    }

    @Test
    void shouldPassStatusFilterToService() throws Exception {

        when(managerJoinRequestService.list(5L, 3L, MembershipStatus.REJECTED))
                .thenReturn(List.of());

        mockMvc.perform(get(URL).param("status", "REJECTED").with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(managerJoinRequestService).list(5L, 3L, MembershipStatus.REJECTED);
    }

    @Test
    void shouldReturn403WhenUserIsNotAManager() throws Exception {

        when(managerJoinRequestService.list(5L, 3L, MembershipStatus.PENDING))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        verify(managerJoinRequestService, never()).list(any(), any(), any());
    }
}