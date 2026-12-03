package com.fixflow.backend.society;
import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.RegistrationRequestAlreadyReviewedException;
import com.fixflow.backend.exception.RegistrationRequestNotFoundException;
import com.fixflow.backend.society.dto.AdminSocietyRegistrationRequestResponse;
import com.fixflow.backend.user.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(AdminSocietyRegistrationRequestController.class)
@Import(SecurityConfig.class)
class AdminSocietyRegistrationRequestControllerTest {

    private static final String URL = "/api/v1/admin/society-registration-requests";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminSocietyRegistrationRequestService adminService;

    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    private AdminSocietyRegistrationRequestResponse sampleResponse() {
        return new AdminSocietyRegistrationRequestResponse(
                1L,
                "Green Valley Residency",
                "MH/PUN/2024/1234",
                "Plot 12, Baner Road",
                "Pune",
                "Maharashtra",
                "411045",
                RegistrationRequestStatus.PENDING,
                Instant.parse("2026-12-02T17:18:16Z"),
                null,
                null,
                new AdminSocietyRegistrationRequestResponse.Requester(
                        2L, "Rahul Sharma", "rahul.fixflow@example.com", "9876543210")
        );
    }
    private RequestPostProcessor loggedInAs(Long userId, String... authorities) {
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        when(userDetails.getUserId()).thenReturn(userId);

        return authentication(new UsernamePasswordAuthenticationToken(
                userDetails, null,
                Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList()));
    }

    private AdminSocietyRegistrationRequestResponse approvedResponse() {
        return new AdminSocietyRegistrationRequestResponse(
                1L, "Green Valley Residency", "MH/PUN/2024/1234",
                "Plot 12, Baner Road", "Pune", "Maharashtra", "411045",
                RegistrationRequestStatus.APPROVED,
                Instant.parse("2026-12-02T17:18:16Z"),
                Instant.parse("2026-12-03T11:10:00Z"),
                null,
                new AdminSocietyRegistrationRequestResponse.Requester(
                        2L, "Rahul Sharma", "rahul.fixflow@example.com", "9876543210"));
    }

    @Test
    void approve_shouldReturn200AndPassSessionAdminIdToService() throws Exception {

        when(adminService.approve(1L, 10L)).thenReturn(approvedResponse());

        mockMvc.perform(post(URL + "/1/approve")
                        .with(loggedInAs(10L, "ROLE_PLATFORM_ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.requester.id").value(2));

        // 1 is the REQUEST id from the URL, 10 is the ADMIN's user id from the session
        verify(adminService).approve(1L, 10L);
    }

    @Test
    void approve_shouldReturn404WhenRequestNotFound() throws Exception {

        when(adminService.approve(999L, 10L))
                .thenThrow(new RegistrationRequestNotFoundException("Society registration request not found"));

        mockMvc.perform(post(URL + "/999/approve")
                        .with(loggedInAs(10L, "ROLE_PLATFORM_ADMIN"))
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Society registration request not found"));
    }

    @Test
    void approve_shouldReturn409WhenAlreadyReviewed() throws Exception {

        when(adminService.approve(1L, 10L))
                .thenThrow(new RegistrationRequestAlreadyReviewedException("This request has already been reviewed"));

        mockMvc.perform(post(URL + "/1/approve")
                        .with(loggedInAs(10L, "ROLE_PLATFORM_ADMIN"))
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This request has already been reviewed"));
    }

    @Test
    void approve_shouldReturn403WithoutCsrfToken() throws Exception {

        mockMvc.perform(post(URL + "/1/approve")
                        .with(loggedInAs(10L, "ROLE_PLATFORM_ADMIN")))
                .andExpect(status().isForbidden());

        verify(adminService, never()).approve(any(), any());
    }

    @Test
    void approve_shouldReturn403ForNonAdmin() throws Exception {

        // csrf() is present, so this 403 can only come from the role rule
        mockMvc.perform(post(URL + "/1/approve")
                        .with(loggedInAs(2L))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        verify(adminService, never()).approve(any(), any());
    }

    @Test
    void approve_shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(post(URL + "/1/approve").with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(adminService, never()).approve(any(), any());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void shouldListPendingRequestsByDefaultForPlatformAdmin() throws Exception {

        when(adminService.listByStatus(RegistrationRequestStatus.PENDING))
                .thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].requester.id").value(2))
                .andExpect(jsonPath("$[0].requester.email").value("rahul.fixflow@example.com"));

        verify(adminService).listByStatus(RegistrationRequestStatus.PENDING);
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void shouldPassStatusFilterToService() throws Exception {

        when(adminService.listByStatus(RegistrationRequestStatus.APPROVED))
                .thenReturn(List.of());

        mockMvc.perform(get(URL).param("status", "APPROVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(adminService).listByStatus(RegistrationRequestStatus.APPROVED);
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void shouldReturn400ForUnknownStatus() throws Exception {

        mockMvc.perform(get(URL).param("status", "banana"))
                .andExpect(status().isBadRequest());

        verify(adminService, never()).listByStatus(any());
    }

    @Test
    @WithMockUser
    void shouldReturn403ForNormalUser() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isForbidden());

        verify(adminService, never()).listByStatus(any());
    }

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        verify(adminService, never()).listByStatus(any());
    }

    private static final String REJECT_BODY = """
        { "reason": "Registration number could not be verified" }
        """;

    @Test
    void reject_shouldReturn200AndPassReasonAndSessionAdminIdToService() throws Exception {

        when(adminService.reject(1L, 10L, "Registration number could not be verified"))
                .thenReturn(approvedResponse());

        mockMvc.perform(post(URL + "/1/reject")
                        .with(loggedInAs(10L, "ROLE_PLATFORM_ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REJECT_BODY))
                .andExpect(status().isOk());

        verify(adminService).reject(1L, 10L, "Registration number could not be verified");
    }

    @Test
    void reject_shouldReturn400WhenReasonIsBlank() throws Exception {

        mockMvc.perform(post(URL + "/1/reject")
                        .with(loggedInAs(10L, "ROLE_PLATFORM_ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"reason\": \"\" }"))
                .andExpect(status().isBadRequest());

        verify(adminService, never()).reject(any(), any(), any());
    }

    @Test
    void reject_shouldReturn404WhenRequestNotFound() throws Exception {

        when(adminService.reject(999L, 10L, "Registration number could not be verified"))
                .thenThrow(new RegistrationRequestNotFoundException("Society registration request not found"));

        mockMvc.perform(post(URL + "/999/reject")
                        .with(loggedInAs(10L, "ROLE_PLATFORM_ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REJECT_BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void reject_shouldReturn409WhenAlreadyReviewed() throws Exception {

        when(adminService.reject(1L, 10L, "Registration number could not be verified"))
                .thenThrow(new RegistrationRequestAlreadyReviewedException("This request has already been reviewed"));

        mockMvc.perform(post(URL + "/1/reject")
                        .with(loggedInAs(10L, "ROLE_PLATFORM_ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REJECT_BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void reject_shouldReturn403ForNonAdmin() throws Exception {

        mockMvc.perform(post(URL + "/1/reject")
                        .with(loggedInAs(2L))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REJECT_BODY))
                .andExpect(status().isForbidden());

        verify(adminService, never()).reject(any(), any(), any());
    }

    @Test
    void reject_shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(post(URL + "/1/reject")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REJECT_BODY))
                .andExpect(status().isUnauthorized());
    }
}