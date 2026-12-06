package com.fixflow.backend.building;

import com.fixflow.backend.building.dto.BuildingResponse;
import com.fixflow.backend.building.dto.CreateBuildingRequest;
import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.BuildingNameAlreadyExistsException;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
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

@WebMvcTest(BuildingController.class)
@Import(SecurityConfig.class)
class BuildingControllerTest {

    private static final String URL = "/api/v1/societies/3/buildings";
    private static final String BODY = "{ \"name\": \"Tower A\" }";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BuildingService buildingService;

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

        when(buildingService.create(eq(5L), eq(3L), any(CreateBuildingRequest.class)))
                .thenReturn(new BuildingResponse(1L, "Tower A", Instant.parse("2026-12-06T15:46:14Z")));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Tower A"));

        // 5 is the user from the session, 3 is the society from the URL
        verify(buildingService).create(eq(5L), eq(3L), any(CreateBuildingRequest.class));
    }

    @Test
    void shouldReturn403WithForbiddenLabelWhenUserIsNotAManager() throws Exception {

        when(buildingService.create(eq(5L), eq(3L), any(CreateBuildingRequest.class)))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("You do not have access to this society"));
    }

    @Test
    void shouldReturn409WhenBuildingNameAlreadyExists() throws Exception {

        when(buildingService.create(eq(5L), eq(3L), any(CreateBuildingRequest.class)))
                .thenThrow(new BuildingNameAlreadyExistsException(
                        "A building with this name already exists in this society"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturn400WhenNameIsBlank() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"name\": \"\" }"))
                .andExpect(status().isBadRequest());

        verify(buildingService, never()).create(any(), any(), any());
    }

    @Test
    void shouldReturn403WhenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden());

        verify(buildingService, never()).create(any(), any(), any());
    }

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(post(URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isUnauthorized());

        verify(buildingService, never()).create(any(), any(), any());
    }

    @Test
    void list_shouldReturnBuildingsUsingSessionUserAndUrlSociety() throws Exception {

        when(buildingService.list(5L, 3L)).thenReturn(List.of(
                new BuildingResponse(1L, "Tower A", Instant.parse("2026-12-06T15:46:14Z"))));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Tower A"));

        verify(buildingService).list(5L, 3L);
    }

    @Test
    void list_shouldReturn403WhenUserIsNotAManager() throws Exception {

        when(buildingService.list(5L, 3L))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void list_shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        verify(buildingService, never()).list(any(), any());
    }
}