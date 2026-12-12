package com.fixflow.backend.membership;

import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.membership.dto.MySocietyMembershipResponse;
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

@WebMvcTest(MembershipController.class)
@Import(SecurityConfig.class)
class MembershipControllerTest {

    private static final String URL = "/api/v1/users/me/societies";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MembershipService membershipService;

    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    private RequestPostProcessor loggedInUser() {
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        when(userDetails.getUserId()).thenReturn(5L);

        return authentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, List.of()));
    }

    @Test
    void shouldReturnMembershipsUsingSessionUserId() throws Exception {

        when(membershipService.findMySocieties(5L)).thenReturn(List.of(
                new MySocietyMembershipResponse(
                        3L, "Green Valley Residency",
                        MembershipRole.SOCIETY_MANAGER, MembershipStatus.ACTIVE,
                        Instant.parse("2026-12-03T11:14:27Z"), null)));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].societyId").value(3))
                .andExpect(jsonPath("$[0].role").value("SOCIETY_MANAGER"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));

        // The ID passed to the service must come from the session, never from the client
        verify(membershipService).findMySocieties(5L);
    }

    @Test
    void shouldReturnEmptyArrayWhenUserHasNoMemberships() throws Exception {

        when(membershipService.findMySocieties(5L)).thenReturn(List.of());

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        verify(membershipService, never()).findMySocieties(any());
    }
}