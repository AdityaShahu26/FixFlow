package com.fixflow.backend.property;

import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.ApartmentFlatNumberAlreadyExistsException;
import com.fixflow.backend.exception.BuildingNotFoundException;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.property.dto.ApartmentResponse;
import com.fixflow.backend.property.dto.CreateApartmentRequest;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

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

@WebMvcTest(ApartmentController.class)
@Import(SecurityConfig.class)
class ApartmentControllerTest {

    private static final String URL = "/api/v1/societies/3/buildings/1/apartments";
    private static final String BODY = "{ \"flatNumber\": \"101\", \"floorNumber\": 1 }";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ApartmentService apartmentService;

    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    private RequestPostProcessor loggedInUser() {
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        when(userDetails.getUserId()).thenReturn(5L);

        return authentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, List.of()));
    }

    @Test
    void shouldReturn201AndPassSessionUserAndUrlIdsToService() throws Exception {

        when(apartmentService.create(eq(5L), eq(3L), eq(1L), any(CreateApartmentRequest.class)))
                .thenReturn(new ApartmentResponse(
                        1L, 1L, "101", 1, Instant.parse("2026-12-09T08:10:34Z")));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.flatNumber").value("101"))
                .andExpect(jsonPath("$.buildingId").value(1));

        // 5 = user from the session, 3 = society from the URL, 1 = building from the URL
        verify(apartmentService).create(eq(5L), eq(3L), eq(1L), any(CreateApartmentRequest.class));
    }

    @Test
    void shouldReturn403WhenUserIsNotAManager() throws Exception {

        when(apartmentService.create(eq(5L), eq(3L), eq(1L), any(CreateApartmentRequest.class)))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("You do not have access to this society"));
    }

    @Test
    void shouldReturn404WhenBuildingNotFoundInSociety() throws Exception {

        when(apartmentService.create(eq(5L), eq(3L), eq(1L), any(CreateApartmentRequest.class)))
                .thenThrow(new BuildingNotFoundException("Building not found"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Building not found"));
    }

    @Test
    void shouldReturn409WhenFlatNumberAlreadyExists() throws Exception {

        when(apartmentService.create(eq(5L), eq(3L), eq(1L), any(CreateApartmentRequest.class)))
                .thenThrow(new ApartmentFlatNumberAlreadyExistsException(
                        "An apartment with this flat number already exists in this building"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturn400WhenFlatNumberIsBlank() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"flatNumber\": \"\", \"floorNumber\": 1 }"))
                .andExpect(status().isBadRequest());

        verify(apartmentService, never()).create(any(), any(), any(), any());
    }

    @Test
    void shouldReturn400WhenFloorNumberIsAboveFifty() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"flatNumber\": \"101\", \"floorNumber\": 51 }"))
                .andExpect(status().isBadRequest());

        verify(apartmentService, never()).create(any(), any(), any(), any());
    }

    @Test
    void shouldReturn400WhenFloorNumberIsNegative() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"flatNumber\": \"101\", \"floorNumber\": -1 }"))
                .andExpect(status().isBadRequest());

        verify(apartmentService, never()).create(any(), any(), any(), any());
    }

    @Test
    void shouldReturn403WhenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden());

        verify(apartmentService, never()).create(any(), any(), any(), any());
    }

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(post(URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isUnauthorized());

        verify(apartmentService, never()).create(any(), any(), any(), any());
    }

    @Test
    void list_shouldReturnApartmentsUsingSessionUserAndUrlIds() throws Exception {

        when(apartmentService.list(5L, 3L, 1L)).thenReturn(List.of(
                new ApartmentResponse(1L, 1L, "101", 1, Instant.parse("2026-12-09T08:10:34Z"))));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].flatNumber").value("101"));

        verify(apartmentService).list(5L, 3L, 1L);
    }

    @Test
    void list_shouldReturn404WhenBuildingNotFoundInSociety() throws Exception {

        when(apartmentService.list(5L, 3L, 1L))
                .thenThrow(new BuildingNotFoundException("Building not found"));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Building not found"));
    }

    @Test
    void list_shouldReturn403WhenUserIsNotAManager() throws Exception {

        when(apartmentService.list(5L, 3L, 1L))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void list_shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        verify(apartmentService, never()).list(any(), any(), any());
    }
}