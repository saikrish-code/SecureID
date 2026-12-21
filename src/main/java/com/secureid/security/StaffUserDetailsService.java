package com.secureid.security;

import com.secureid.model.StaffUser;
import com.secureid.repository.StaffUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Lets Spring Security look up a staff member (with the stored BCrypt hash) during login. */
@Service
public class StaffUserDetailsService implements UserDetailsService {

    private final StaffUserRepository staff;

    public StaffUserDetailsService(StaffUserRepository staff) {
        this.staff = staff;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        StaffUser user = staff.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
        return User.withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .roles(user.getRole().name())   // adds the "ROLE_" prefix: ROLE_ADMIN / ROLE_OFFICER
                .disabled(!user.isEnabled())
                .build();
    }
}
