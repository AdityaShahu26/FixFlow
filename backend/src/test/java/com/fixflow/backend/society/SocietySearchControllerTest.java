package com.fixflow.backend.society;

import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.InvalidSearchQueryException;
import com.fixflow.backend.society.dto.SocietySearchResult;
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

@WebMvcTest(SocietySearchController.class)
@Import(SecurityConfig.class)
class SocietySearchControllerTest {

    private static final String URL = "/api/v1/societies/search";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SocietySearchService searchService;

    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    private RequestPostProcessor loggedInUser() {
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        return authentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, List.of()));
    }

    @Test
    void shouldReturnMatchingSocietiesWithoutAddressDetails() throws Exception {

        when(searchService.search("green")).thenReturn(List.of(
                new SocietySearchResult(1L, "Green Valley Residency", "Pune")));

        mockMvc.perform(get(URL).param("name", "green").with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Green Valley Residency"))
                .andExpect(jsonPath("$[0].city").value("Pune"))
                .andExpect(jsonPath("$[0].address").doesNotExist())
                .andExpect(jsonPath("$[0].registrationNumber").doesNotExist());
    }

    @Test
    void shouldReturn400WhenSearchTextIsTooShort() throws Exception {

        when(searchService.search("g"))
                .thenThrow(new InvalidSearchQueryException("Search text must be at least 2 characters"));

        mockMvc.perform(get(URL).param("name", "g").with(loggedInUser()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(get(URL).param("name", "green"))
                .andExpect(status().isUnauthorized());

        verify(searchService, never()).search(any());
    }
}