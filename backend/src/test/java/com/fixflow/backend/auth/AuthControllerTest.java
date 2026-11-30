package com.fixflow.backend.auth;


import com.fixflow.backend.config.SecurityConfig;
import com.fixflow.backend.user.CustomUserDetails;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import com.fixflow.backend.user.dto.LoginRequest;
import com.fixflow.backend.user.dto.LoginResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private DaoAuthenticationProvider authenticationProvider;

    @MockitoBean
    private Authentication authentication;
    @Test
    void shouldReturn200WhenLoginIsSuccessful() throws Exception {

        LoginRequest request = new LoginRequest(
                "rahul@example.com",
                "SecurePass123"
        );

        LoginResponse response = new LoginResponse(
                1L,
                "Rahul Sharma",
                "rahul@example.com"
        );

        Authentication authentication = mock(Authentication.class);
        CustomUserDetails userDetails = mock(CustomUserDetails.class);

        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(userDetails.getUserId()).thenReturn(1L);
        when(userDetails.getFullName()).thenReturn("Rahul Sharma");
        when(userDetails.getUsername()).thenReturn("rahul@example.com");
        when(authentication.isAuthenticated()).thenReturn(true);

        AuthService.LoginResult loginResult =
                new AuthService.LoginResult(authentication, response);

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(loginResult);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                    "email": "rahul@example.com",
                    "password": "SecurePass123"
                }
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Rahul Sharma"))
                .andExpect(jsonPath("$.email").value("rahul@example.com"))
                .andReturn();

        MockHttpSession session =
                (MockHttpSession) result.getRequest().getSession(false);

        SecurityContext securityContext =
                (SecurityContext) session.getAttribute(
                        HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY
                );

        assertNotNull(session);
        assertNotNull(securityContext);
        assertNotNull(securityContext.getAuthentication());
        assertTrue(securityContext.getAuthentication().isAuthenticated());
    }

    @Test
    void shouldReturnCurrentUserWhenAuthenticated() throws Exception {

        LoginRequest request =
                new LoginRequest("rahul@example.com", "SecurePass123");

        LoginResponse response =
                new LoginResponse(1L, "Rahul Sharma", "rahul@example.com");

        Authentication authentication = mock(Authentication.class);

        CustomUserDetails userDetails = mock(CustomUserDetails.class);

        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(userDetails);

        when(userDetails.getUserId()).thenReturn(1L);
        when(userDetails.getFullName()).thenReturn("Rahul Sharma");
        when(userDetails.getUsername()).thenReturn("rahul@example.com");

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(new AuthService.LoginResult(authentication, response));

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "email": "rahul@example.com",
                              "password": "SecurePass123"
                            }
                            """))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session =
                (MockHttpSession) loginResult.getRequest().getSession(false);

        assertNotNull(session);

        mockMvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Rahul Sharma"))
                .andExpect(jsonPath("$.email").value("rahul@example.com"));
    }
    @Test
    void shouldReturn401WhenUserIsNotAuthenticated() throws Exception {

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldInvalidateSessionWhenUserLogsOut() throws Exception {

        LoginResponse response =
                new LoginResponse(1L, "Rahul Sharma", "rahul@example.com");

        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(new AuthService.LoginResult(authentication, response));

        // Step 1: Login
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "email": "rahul@example.com",
                              "password": "SecurePass123"
                            }
                            """))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session =
                (MockHttpSession) loginResult.getRequest().getSession(false);

        assertNotNull(session);

        // Step 2: Logout using the same session
        mockMvc.perform(post("/api/v1/auth/logout")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isOk());

        // Step 3: Try accessing a protected endpoint
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

}
