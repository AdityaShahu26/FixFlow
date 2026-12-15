package com.fixflow.backend.membership;

import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.membership.dto.MemberResponse;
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

@WebMvcTest(SocietyMemberController.class)
@Import(SecurityConfig.class)
class SocietyMemberControllerTest {

    private static final String URL = "/api/v1/societies/3/members";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SocietyMemberService societyMemberService;

    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    private RequestPostProcessor loggedInUser() {
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        when(userDetails.getUserId()).thenReturn(5L);

        return authentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, List.of()));
    }

    @Test
    void shouldListMembersUsingSessionUserAndUrlSociety() throws Exception {

        when(societyMemberService.list(5L, 3L)).thenReturn(List.of(
                new MemberResponse(4L, "Arjun Deshmukh", "user05@fixflow.test", "9876543205",
                        MembershipRole.RESIDENT, MembershipStatus.ACTIVE,
                        Instant.parse("2026-12-14T08:09:17Z"))));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].membershipId").value(4))
                .andExpect(jsonPath("$[0].role").value("RESIDENT"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));

        // 5 = manager from the session, 3 = society from the URL
        verify(societyMemberService).list(5L, 3L);
    }

    @Test
    void shouldReturn403WhenUserIsNotAManager() throws Exception {

        when(societyMemberService.list(5L, 3L))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        verify(societyMemberService, never()).list(any(), any());
    }
}