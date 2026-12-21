package com.secureid.security;

import org.springframework.stereotype.Component;

/** Temporary: everyone is the same user until authentication is added. */
@Component
public class PlaceholderUserProvider implements CurrentUserProvider {

    @Override
    public String currentUser() {
        return "placeholder-user";
    }
}
