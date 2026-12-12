package com.fixflow.backend.membership;

import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.MembershipAlreadyExistsException;
import com.fixflow.backend.exception.SocietyNotFoundException;
import com.fixflow.backend.membership.dto.CreateJoinRequest;
import com.fixflow.backend.membership.dto.JoinRequestResponse;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JoinRequestController.class)
@Import(SecurityConfig.class)
class JoinRequestControllerTest {

    private static final String URL = "/api/v1/societies/3/join-requests";
    private static final String BODY =
            "{ \"buildingName\": \"Tower A\", \"flatNumber\": \"101\", \"relationship\": \"TENANT\" }";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JoinRequestService joinRequestService;

    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    private RequestPostProcessor loggedInUser() {
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        when(userDetails.getUserId()).thenReturn(5L);

        return authentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, List.of()));
    }

    @Test
    void shouldReturn201AndPassSessionUserAndUrlSocietyToService() throws Exception {

        when(joinRequestService.create(eq(5L), eq(3L), any(CreateJoinRequest.class)))
                .thenReturn(new JoinRequestResponse(
                        9L, 3L, "Tower A", "101", ApartmentRelationship.TENANT,
                        MembershipStatus.PENDING, Instant.parse("2026-12-12T07:00:00Z")));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.membershipId").value(9))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.relationship").value("TENANT"));

        // 5 = user from the session, 3 = society from the URL
        verify(joinRequestService).create(eq(5L), eq(3L), any(CreateJoinRequest.class));
    }

    @Test
    void shouldReturn404WhenSocietyNotFound() throws Exception {

        when(joinRequestService.create(eq(5L), eq(3L), any(CreateJoinRequest.class)))
                .thenThrow(new SocietyNotFoundException("Society not found"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Society not found"));
    }

    @Test
    void shouldReturn409WhenMembershipAlreadyExists() throws Exception {

        when(joinRequestService.create(eq(5L), eq(3L), any(CreateJoinRequest.class)))
                .thenThrow(new MembershipAlreadyExistsException(
                        "You already have a membership or a pending request for this society"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturn400WhenRelationshipIsMissing() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"buildingName\": \"Tower A\", \"flatNumber\": \"101\" }"))
                .andExpect(status().isBadRequest());

        verify(joinRequestService, never()).create(any(), any(), any());
    }

    @Test
    void shouldReturn403WhenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden());

        verify(joinRequestService, never()).create(any(), any(), any());
    }

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(post(URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isUnauthorized());

        verify(joinRequestService, never()).create(any(), any(), any());
    }
}