package com.fixflow.backend.user;

import com.fixflow.backend.platform.PlatformAdminRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PlatformAdminRepository platformAdminRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    void loadUserByUsername_shouldGrantPlatformAdminAuthorityToAdmin() {

        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(userRepository.findByEmailIgnoreCase("rahul@example.com"))
                .thenReturn(Optional.of(user));
        when(platformAdminRepository.existsById(1L)).thenReturn(true);

        UserDetails details = userDetailsService.loadUserByUsername("rahul@example.com");

        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PLATFORM_ADMIN")));
    }

    @Test
    void loadUserByUsername_shouldGiveNoAuthoritiesToNormalUser() {

        User user = mock(User.class);
        when(user.getId()).thenReturn(2L);
        when(userRepository.findByEmailIgnoreCase("rahul.fixflow@example.com"))
                .thenReturn(Optional.of(user));
        when(platformAdminRepository.existsById(2L)).thenReturn(false);

        UserDetails details = userDetailsService.loadUserByUsername("rahul.fixflow@example.com");

        assertTrue(details.getAuthorities().isEmpty());
    }

    @Test
    void loadUserByUsername_shouldThrowWhenUserNotFound() {

        when(userRepository.findByEmailIgnoreCase("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("missing@example.com")
        );

        verifyNoInteractions(platformAdminRepository);
    }
}