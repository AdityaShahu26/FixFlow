package com.fixflow.backend.membership;

import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.JoinRequestAlreadyDecidedException;
import com.fixflow.backend.exception.JoinRequestNotFoundException;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.membership.dto.JoinRequestDecisionResponse;
import com.fixflow.backend.membership.dto.ManagerJoinRequestResponse;
import com.fixflow.backend.property.ApartmentRelationship;
import com.fixflow.backend.user.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    private static final String REJECT_BODY = "{ \"reason\": \"We could not verify your flat\" }";

    private JoinRequestDecisionResponse decision(MembershipStatus status) {
        return new JoinRequestDecisionResponse(9L, status, null, null);
    }

    @Test
    void approve_shouldReturn200AndPassSessionManagerAndUrlIds() throws Exception {

        when(managerJoinRequestService.approve(5L, 3L, 9L))
                .thenReturn(decision(MembershipStatus.ACTIVE));

        mockMvc.perform(post(URL + "/9/approve").with(loggedInUser()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // 5 = manager from the session, 3 = society from the URL, 9 = membership from the URL
        verify(managerJoinRequestService).approve(5L, 3L, 9L);
    }

    @Test
    void approve_shouldReturn404WhenJoinRequestNotFound() throws Exception {

        when(managerJoinRequestService.approve(5L, 3L, 9L))
                .thenThrow(new JoinRequestNotFoundException("Join request not found"));

        mockMvc.perform(post(URL + "/9/approve").with(loggedInUser()).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Join request not found"));
    }

    @Test
    void approve_shouldReturn409WhenAlreadyDecided() throws Exception {

        when(managerJoinRequestService.approve(5L, 3L, 9L))
                .thenThrow(new JoinRequestAlreadyDecidedException("This join request has already been decided"));

        mockMvc.perform(post(URL + "/9/approve").with(loggedInUser()).with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void approve_shouldReturn403WhenUserIsNotAManager() throws Exception {

        when(managerJoinRequestService.approve(5L, 3L, 9L))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        mockMvc.perform(post(URL + "/9/approve").with(loggedInUser()).with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void approve_shouldReturn403WithoutCsrfToken() throws Exception {

        mockMvc.perform(post(URL + "/9/approve").with(loggedInUser()))
                .andExpect(status().isForbidden());

        verify(managerJoinRequestService, never()).approve(any(), any(), any());
    }

    @Test
    void approve_shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(post(URL + "/9/approve").with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(managerJoinRequestService, never()).approve(any(), any(), any());
    }

    @Test
    void reject_shouldReturn200AndPassReasonAndSessionManager() throws Exception {

        when(managerJoinRequestService.reject(5L, 3L, 9L, "We could not verify your flat"))
                .thenReturn(decision(MembershipStatus.REJECTED));

        mockMvc.perform(post(URL + "/9/reject")
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REJECT_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        verify(managerJoinRequestService).reject(5L, 3L, 9L, "We could not verify your flat");
    }

    @Test
    void reject_shouldReturn400WhenReasonIsBlank() throws Exception {

        mockMvc.perform(post(URL + "/9/reject")
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"reason\": \"  \" }"))
                .andExpect(status().isBadRequest());

        verify(managerJoinRequestService, never()).reject(any(), any(), any(), any());
    }

    @Test
    void reject_shouldReturn409WhenAlreadyDecided() throws Exception {

        when(managerJoinRequestService.reject(5L, 3L, 9L, "We could not verify your flat"))
                .thenThrow(new JoinRequestAlreadyDecidedException("This join request has already been decided"));

        mockMvc.perform(post(URL + "/9/reject")
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REJECT_BODY))
                .andExpect(status().isConflict());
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