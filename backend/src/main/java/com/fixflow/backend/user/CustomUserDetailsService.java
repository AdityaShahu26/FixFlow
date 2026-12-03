
package com.fixflow.backend.user;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import com.fixflow.backend.platform.PlatformAdminRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PlatformAdminRepository platformAdminRepository;

    public CustomUserDetailsService(
            UserRepository userRepository,
            PlatformAdminRepository platformAdminRepository) {
        this.userRepository = userRepository;
        this.platformAdminRepository = platformAdminRepository;
    }


    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User not found with email: " + email
                ));

        boolean platformAdmin = platformAdminRepository.existsById(user.getId());

        return new CustomUserDetails(user, platformAdmin);
    }
}
