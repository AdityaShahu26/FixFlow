package com.fixflow.backend.society;

import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.PendingRegistrationRequestExistsException;
import com.fixflow.backend.exception.SocietyRegistrationNumberExistsException;
import com.fixflow.backend.society.dto.CreateSocietyRegistrationRequest;
import com.fixflow.backend.society.dto.MySocietyRegistrationRequestResponse;
import com.fixflow.backend.society.dto.SocietyRegistrationRequestResponse;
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

@WebMvcTest(SocietyRegistrationRequestController.class)
@Import(SecurityConfig.class)
class SocietyRegistrationRequestControllerTest {

    private static final String URL = "/api/v1/society-registration-requests";

    private static final String VALID_BODY = """
            {
              "name": "Green Valley Residency",
              "registrationNumber": "MH/PUN/2024/1234",
              "address": "Plot 12, Baner Road",
              "city": "Pune",
              "state": "Maharashtra",
              "postalCode": "411045"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SocietyRegistrationRequestService requestService;

    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    private RequestPostProcessor loggedInUser() {
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        when(userDetails.getUserId()).thenReturn(1L);

        return authentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, List.of()));
    }

    @Test
    void shouldReturn201WhenRequestIsValid() throws Exception {

        SocietyRegistrationRequestResponse response = new SocietyRegistrationRequestResponse(
                7L,
                "Green Valley Residency",
                "MH/PUN/2024/1234",
                "Plot 12, Baner Road",
                "Pune",
                "Maharashtra",
                "411045",
                RegistrationRequestStatus.PENDING,
                Instant.parse("2026-12-01T10:15:30Z")
        );

        when(requestService.submit(eq(1L), any(CreateSocietyRegistrationRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.name").value("Green Valley Residency"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        // The requester ID must come from the session (1L), never from the body
        verify(requestService).submit(eq(1L), any(CreateSocietyRegistrationRequest.class));
    }

    @Test
    void shouldReturn409WhenUserAlreadyHasPendingRequest() throws Exception {

        when(requestService.submit(eq(1L), any(CreateSocietyRegistrationRequest.class)))
                .thenThrow(new PendingRegistrationRequestExistsException(
                        "You already have a pending society registration request"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("You already have a pending society registration request"));
    }

    @Test
    void shouldReturn409WhenRegistrationNumberAlreadyExists() throws Exception {

        when(requestService.submit(eq(1L), any(CreateSocietyRegistrationRequest.class)))
                .thenThrow(new SocietyRegistrationNumberExistsException(
                        "A society with this registration number is already registered"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("A society with this registration number is already registered"));
    }

    @Test
    void shouldReturn400WhenNameIsBlank() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "address": "Plot 12, Baner Road",
                                  "city": "Pune",
                                  "state": "Maharashtra",
                                  "postalCode": "411045"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Validation must stop the request before it reaches the service
        verify(requestService, never()).submit(any(), any());
    }

    @Test
    void shouldReturn403WhenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());

        verify(requestService, never()).submit(any(), any());
    }

    @Test
    void shouldReturn401WhenUserIsNotAuthenticated() throws Exception {

        // csrf() is included so the request gets past the CSRF filter
        // and is rejected for being unauthenticated instead
        mockMvc.perform(post(URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verify(requestService, never()).submit(any(), any());
    }
    @Test
    void mine_shouldReturnOwnRequestsUsingSessionUserId() throws Exception {

        MySocietyRegistrationRequestResponse response = new MySocietyRegistrationRequestResponse(
                7L, "Green Valley Residency", "MH/PUN/2024/1234",
                "Plot 12, Baner Road", "Pune", "Maharashtra", "411045",
                RegistrationRequestStatus.PENDING,
                Instant.parse("2026-12-01T10:15:30Z"),
                null, null, null);

        when(requestService.findMine(1L)).thenReturn(List.of(response));

        mockMvc.perform(get(URL + "/mine").with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        // The ID passed to the service must come from the session, never from the client
        verify(requestService).findMine(1L);
    }

    @Test
    void mine_shouldReturnEmptyArrayWhenUserHasNoRequests() throws Exception {

        when(requestService.findMine(1L)).thenReturn(List.of());

        mockMvc.perform(get(URL + "/mine").with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void mine_shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(get(URL + "/mine"))
                .andExpect(status().isUnauthorized());

        verify(requestService, never()).findMine(any());
    }
}