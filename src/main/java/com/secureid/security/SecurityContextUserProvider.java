package com.secureid.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Name of the user whose token was accepted for this request ("system" outside a request). */
@Component
public class SecurityContextUserProvider implements CurrentUserProvider {

    @Override
    public String currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return "system";
        }
        return auth.getName();   // the JWT "sub" claim, i.e. the username
    }
}
