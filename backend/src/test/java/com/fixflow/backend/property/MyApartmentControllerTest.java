package com.fixflow.backend.property;

import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.property.dto.MyApartmentResponse;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MyApartmentController.class)
@Import(SecurityConfig.class)
class MyApartmentControllerTest {

    private static final String URL = "/api/v1/societies/3/my-apartments";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MyApartmentService myApartmentService;

    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    private RequestPostProcessor loggedInUser() {
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        when(userDetails.getUserId()).thenReturn(5L);

        return authentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, List.of()));
    }

    @Test
    void shouldReturnApartmentsUsingSessionUserAndUrlSociety() throws Exception {

        when(myApartmentService.list(5L, 3L)).thenReturn(List.of(
                new MyApartmentResponse(1L, "Tower A", "101", ApartmentRelationship.TENANT)));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].apartmentId").value(1))
                .andExpect(jsonPath("$[0].buildingName").value("Tower A"))
                .andExpect(jsonPath("$[0].relationship").value("TENANT"));

        verify(myApartmentService).list(5L, 3L);
    }

    @Test
    void shouldReturn403WhenUserIsNotAnActiveMember() throws Exception {

        when(myApartmentService.list(5L, 3L))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        verify(myApartmentService, never()).list(any(), any());
    }
}