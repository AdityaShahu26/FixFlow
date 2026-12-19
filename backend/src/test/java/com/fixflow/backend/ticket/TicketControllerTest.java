package com.fixflow.backend.ticket;

import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.exception.ApartmentNotFoundException;
import com.fixflow.backend.exception.InvalidTicketException;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.ticket.dto.CreateTicketRequest;
import com.fixflow.backend.ticket.dto.TicketResponse;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TicketController.class)
@Import(SecurityConfig.class)
class TicketControllerTest {

    private static final String URL = "/api/v1/societies/3/tickets";
    private static final String BODY =
            "{ \"title\": \"Tap leaking\", \"description\": \"Kitchen tap leaks\", \"apartmentId\": 1 }";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TicketService ticketService;

    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    private RequestPostProcessor loggedInUser() {
        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        when(userDetails.getUserId()).thenReturn(5L);

        return authentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, List.of()));
    }

    @Test
    void shouldReturn201AndPassSessionUserAndUrlSociety() throws Exception {

        when(ticketService.create(eq(5L), eq(3L), any(CreateTicketRequest.class)))
                .thenReturn(new TicketResponse(1L, 3L, 1L, null, "Tap leaking",
                        "Kitchen tap leaks", TicketStatus.OPEN, Instant.parse("2026-12-18T10:11:04Z")));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("OPEN"));

        verify(ticketService).create(eq(5L), eq(3L), any(CreateTicketRequest.class));
    }

    @Test
    void shouldReturn400WhenServiceRejectsTheTicketAsInvalid() throws Exception {

        when(ticketService.create(eq(5L), eq(3L), any(CreateTicketRequest.class)))
                .thenThrow(new InvalidTicketException("Provide an apartment or a location"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Provide an apartment or a location"));
    }

    @Test
    void shouldReturn404WhenApartmentIsNotFoundForThisUser() throws Exception {

        when(ticketService.create(eq(5L), eq(3L), any(CreateTicketRequest.class)))
                .thenThrow(new ApartmentNotFoundException("Apartment not found"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Apartment not found"));
    }

    @Test
    void shouldReturn403WhenUserIsNotAllowedToCreateTickets() throws Exception {

        when(ticketService.create(eq(5L), eq(3L), any(CreateTicketRequest.class)))
                .thenThrow(new SocietyAccessDeniedException("Technicians cannot create tickets"));

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void shouldReturn400WhenTitleIsBlank() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"title\": \"\", \"description\": \"Leak\", \"apartmentId\": 1 }"))
                .andExpect(status().isBadRequest());

        verify(ticketService, never()).create(any(), any(), any());
    }

    @Test
    void shouldReturn403WhenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(URL)
                        .with(loggedInUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden());

        verify(ticketService, never()).create(any(), any(), any());
    }

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(post(URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isUnauthorized());

        verify(ticketService, never()).create(any(), any(), any());
    }

    @Test
    void list_shouldReturnTicketsUsingSessionUserAndUrlSociety() throws Exception {

        when(ticketService.list(5L, 3L)).thenReturn(List.of(
                new TicketResponse(1L, 3L, 1L, null, "Tap leaking", "Kitchen tap leaks",
                        TicketStatus.OPEN, Instant.parse("2026-12-18T10:11:04Z"))));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Tap leaking"))
                .andExpect(jsonPath("$[0].status").value("OPEN"));

        verify(ticketService).list(5L, 3L);
    }

    @Test
    void list_shouldReturn403WhenUserIsNotAnActiveMember() throws Exception {

        when(ticketService.list(5L, 3L))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        mockMvc.perform(get(URL).with(loggedInUser()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void list_shouldReturn401WhenNotAuthenticated() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        verify(ticketService, never()).list(any(), any());
    }
}
