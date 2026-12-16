package com.fixflow.backend.membership;

import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.MembershipAlreadyExistsException;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.exception.UserNotFoundException;
import com.fixflow.backend.membership.dto.MemberResponse;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TechnicianController.class)
@Import(SecurityConfig.class)
class TechnicianControllerTest {

    private static final String URL = "/api/v1/societies/3/technicians";
    private static final String BODY = "{ \"email\": \"user08@fixflow.test\" }";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TechnicianService technicianService;

    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    private RequestPostProcessor loggedInUser() {
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        when(userDetails.getUserId()).thenReturn(5L);

        return authentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, List.of()));
    }

    @Test
    void shouldReturn201AndPassSessionManagerAndUrlSociety() throws Exception {

        when(technicianService.add(5L, 3L, "user08@fixflow.test"))
                .thenReturn(new MemberResponse(6L, "Meera Joshi", "user08@fixflow.test", "9876543208",
                        MembershipRole.TECHNICIAN, MembershipStatus.ACTIVE,
                        Instant.parse("2026-12-16T17:05:32Z")));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.membershipId").value(6))
                .andExpect(jsonPath("$.role").value("TECHNICIAN"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // 5 = manager from the session, 3 = society from the URL
        verify(technicianService).add(5L, 3L, "user08@fixflow.test");
    }

    @Test
    void shouldReturn404WhenEmailIsNotRegistered() throws Exception {

        when(technicianService.add(5L, 3L, "user08@fixflow.test"))
                .thenThrow(new UserNotFoundException("No registered user found with this email"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No registered user found with this email"));
    }

    @Test
    void shouldReturn409WhenMembershipAlreadyExists() throws Exception {

        when(technicianService.add(5L, 3L, "user08@fixflow.test"))
                .thenThrow(new MembershipAlreadyExistsException(
                        "This user already has a membership in this society"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturn400WhenEmailIsInvalid() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"email\": \"not-an-email\" }"))
                .andExpect(status().isBadRequest());

        verify(technicianService, never()).add(any(), any(), any());
    }

    @Test
    void shouldReturn403WhenUserIsNotAManager() throws Exception {

        when(technicianService.add(5L, 3L, "user08@fixflow.test"))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void shouldReturn403WhenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden());

        verify(technicianService, never()).add(any(), any(), any());
    }

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(post(URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isUnauthorized());

        verify(technicianService, never()).add(any(), any(), any());
    }
}